package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.export.ExportManager
import com.example.data.export.ExportSummaryItem
import com.example.data.export.ExportTableRow
import com.example.data.local.*
import com.example.data.repository.AmarHisabRepository
import com.example.data.repository.PurchaseItemDraft
import com.example.ui.state.MainAppState
import com.example.util.AnalyticsHelper
import com.example.util.Formatters
import com.example.util.LocaleHelper
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AmarHisabTest {

    private lateinit var context: Context
    private lateinit var db: AmarHisabDatabase
    private lateinit var repo: AmarHisabRepository

    @Before
    fun setup() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AmarHisabDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repo = AmarHisabRepository(db)
    }

    @After
    fun tearDown() {
        db.close()
    }

    @Test
    fun `first launch defaults to bengali and language switching preserves data`() = runTest {
        repo.ensureSeeded()
        val initialSettings = repo.settingsFlow.first()
        assertEquals("bn", initialSettings.language)
        assertFalse(initialSettings.hasSelectedLanguage)

        val personId = repo.savePerson(PersonEntity(name = "Karim", mobile = "01700000000"))
        repo.updateLanguage("en", markSelected = true)
        val updated = repo.settingsFlow.first()
        assertEquals("en", updated.language)
        assertTrue(updated.hasSelectedLanguage)

        val people = repo.peopleFlow.first()
        assertEquals(1, people.size)
        assertEquals(personId, people.first().id)

        repo.updateLanguage("bn", markSelected = true)
        assertEquals("bn", repo.settingsFlow.first().language)
        assertEquals(1, repo.peopleFlow.first().size)
    }

    @Test
    fun `people money accounting edit and delete recalculates balances accurately`() = runTest {
        repo.ensureSeeded()
        val cashAccount = repo.accountsFlow.first().first()
        // Add 5000 Tk deposit into cash
        repo.saveAccountTransaction(
            AccountTransactionEntity(
                accountId = cashAccount.id,
                type = "DEPOSIT",
                amountPoisha = 500_000L
            )
        )
        assertEquals(500_000L, repo.accountsFlow.first().first().currentBalancePoisha)

        val personId = repo.savePerson(PersonEntity(name = "Rahim"))
        // Give 1000 Tk from cash
        val txId = repo.savePersonTransaction(
            PersonTransactionEntity(
                personId = personId,
                type = "LENT_MONEY",
                direction = 1,
                amountPoisha = 100_000L,
                accountId = cashAccount.id
            )
        )
        assertEquals(100_000L, repo.observePerson(personId).first()!!.balancePoisha)
        assertEquals(400_000L, repo.accountsFlow.first().first().currentBalancePoisha)

        // Partial payment received 400 Tk into cash
        repo.savePersonTransaction(
            PersonTransactionEntity(
                personId = personId,
                type = "PARTIAL_PAYMENT",
                direction = -1,
                amountPoisha = 40_000L,
                accountId = cashAccount.id
            )
        )
        assertEquals(60_000L, repo.observePerson(personId).first()!!.balancePoisha)
        assertEquals(440_000L, repo.accountsFlow.first().first().currentBalancePoisha)

        // Edit first transaction from 1000 Tk to 1500 Tk -> receivable becomes 1100 Tk, cash becomes 3900 Tk
        val tx = repo.observePersonTransactions(personId).first().first { it.id == txId }
        repo.savePersonTransaction(tx.copy(amountPoisha = 150_000L))
        assertEquals(110_000L, repo.observePerson(personId).first()!!.balancePoisha)
        assertEquals(390_000L, repo.accountsFlow.first().first().currentBalancePoisha)

        // Delete first transaction -> receivable becomes -400 Tk (payable), cash becomes 5400 Tk
        val editedTx = repo.observePersonTransactions(personId).first().first { it.id == txId }
        repo.deletePersonTransaction(editedTx)
        assertEquals(-40_000L, repo.observePerson(personId).first()!!.balancePoisha)
        assertEquals(540_000L, repo.accountsFlow.first().first().currentBalancePoisha)
    }

    @Test
    fun `shop baki multi product purchase payment return and edit recalculation`() = runTest {
        repo.ensureSeeded()
        val cashAccount = repo.accountsFlow.first().first()
        repo.saveAccountTransaction(
            AccountTransactionEntity(accountId = cashAccount.id, type = "DEPOSIT", amountPoisha = 200_000L) // 2000 Tk
        )

        val shopId = repo.saveShop(ShopEntity(name = "Rahim Store"))
        val items = listOf(
            PurchaseItemDraft("Rice", 5_000L, "KG", 7_000L),      // 5 * 70 = 350 Tk (35000 poisha)
            PurchaseItemDraft("Oil", 2_000L, "LITER", 18_000L),  // 2 * 180 = 360 Tk (36000 poisha)
            PurchaseItemDraft("Sugar", 2_000L, "KG", 14_000L)    // 2 * 140 = 280 Tk (28000 poisha)
        )
        // Total = 990 Tk, Paid = 400 Tk, Due = 590 Tk
        repo.saveShopPurchase(
            shopId = shopId,
            items = items,
            discountPoisha = 0L,
            paidPoisha = 40_000L,
            accountId = cashAccount.id,
            isReturn = false,
            description = "Grocery",
            timestamp = System.currentTimeMillis()
        )

        assertEquals(59_000L, repo.observeShop(shopId).first()!!.duePoisha)
        assertEquals(160_000L, repo.accountsFlow.first().first().currentBalancePoisha)

        // Product return of 90 Tk (no cash refund -> reduces shop due by 90 Tk)
        repo.saveShopPurchase(
            shopId = shopId,
            items = listOf(PurchaseItemDraft("Sugar", 1_000L, "KG", 9_000L)),
            discountPoisha = 0L,
            paidPoisha = 0L,
            accountId = null,
            isReturn = true,
            description = "Returned",
            timestamp = System.currentTimeMillis()
        )
        assertEquals(50_000L, repo.observeShop(shopId).first()!!.duePoisha)

        // Partial payment 300 Tk + 50 Tk discount -> remaining due 150 Tk
        repo.saveShopPayment(
            ShopPaymentEntity(
                shopId = shopId,
                paymentType = "PARTIAL_PAYMENT",
                amountPoisha = 30_000L,
                discountPoisha = 5_000L,
                accountId = cashAccount.id
            )
        )
        assertEquals(15_000L, repo.observeShop(shopId).first()!!.duePoisha)
        assertEquals(130_000L, repo.accountsFlow.first().first().currentBalancePoisha)
    }

    @Test
    fun `account transfers never count as income or expense`() = runTest {
        repo.ensureSeeded()
        val cashAccount = repo.accountsFlow.first().first()
        val bkashId = repo.saveAccount(
            AccountEntity(name = "Personal bKash", type = "BKASH", openingBalancePoisha = 100_000L)
        )
        repo.saveAccountTransaction(
            AccountTransactionEntity(
                accountId = bkashId,
                relatedAccountId = cashAccount.id,
                type = "TRANSFER",
                amountPoisha = 40_000L,
                description = "Cash out"
            )
        )

        val accounts = repo.accountsFlow.first()
        assertEquals(40_000L, accounts.first { it.id == cashAccount.id }.currentBalancePoisha)
        assertEquals(60_000L, accounts.first { it.id == bkashId }.currentBalancePoisha)

        val state = MainAppState(
            accounts = accounts,
            incomeExpenses = repo.incomeExpensesFlow.first(),
            accountTransactions = repo.accountTransactionsFlow.first()
        )
        val summary = AnalyticsHelper.computeDashboardSummary(state)
        assertEquals(0L, summary.todayIncomePoisha)
        assertEquals(0L, summary.todayExpensePoisha)
        assertEquals(100_000L, summary.totalAssetsPoisha)
    }

    @Test
    fun `json backup and restore roundtrip preserves all records and balances`() = runTest {
        repo.ensureSeeded()
        val cash = repo.accountsFlow.first().first()
        val cat = repo.categoriesFlow.first().first { it.type == "INCOME" }
        repo.saveIncomeExpense(
            IncomeExpenseEntity(
                type = "INCOME",
                categoryId = cat.id,
                accountId = cash.id,
                amountPoisha = 250_000L,
                description = "Salary"
            )
        )
        repo.savePerson(PersonEntity(name = "Test Person"))

        val snapshot = repo.createBackupSnapshot()
        val baos = ByteArrayOutputStream()
        ExportManager.writeBackupJson(baos, snapshot)
        val parsed = ExportManager.parseBackupJson(ByteArrayInputStream(baos.toByteArray()))
        assertNotNull(parsed)

        // Wipe and restore
        repo.restoreFromBackup(parsed!!)
        assertEquals(250_000L, repo.accountsFlow.first().first().currentBalancePoisha)
        assertEquals(1, repo.peopleFlow.first().size)
    }

    @Test
    fun `formatters parse bengali and english amounts and generate valid pdf and csv`() {
        assertEquals(35050L, Formatters.parseTakaToPoisha("350.50"))
        assertEquals(35050L, Formatters.parseTakaToPoisha("৩৫০.৫০"))
        assertTrue(Formatters.formatPoisha(125_000L, "bn").contains("৳"))
        assertTrue(Formatters.formatPoisha(125_000L, "en").contains("1,250"))

        val bnCtx = LocaleHelper.createLocalizedContext(context, "bn")
        val enCtx = LocaleHelper.createLocalizedContext(context, "en")
        assertEquals("মাসিক", bnCtx.getString(R.string.rep_monthly))
        assertEquals("Monthly", enCtx.getString(R.string.rep_monthly))

        val state = MainAppState(
            settings = AppSettingsEntity(language = "bn", hasSelectedLanguage = true),
            people = listOf(PersonEntity(id = 1, name = "Karim", balancePoisha = 50_000L))
        )
        val ledger = AnalyticsHelper.buildUnifiedLedger(state, bnCtx)
        val pdfRows = AnalyticsHelper.ledgerToPdfRows(ledger, bnCtx, "bn")
        assertNotNull(pdfRows)

        val csvOut = ByteArrayOutputStream()
        ExportManager.writeCsv(
            csvOut,
            listOf(bnCtx.getString(R.string.pdf_col_date), bnCtx.getString(R.string.pdf_col_amount)),
            listOf(listOf("২৭-১১-২০২৬", "১০০০"))
        )
        val csvText = csvOut.toString(Charsets.UTF_8.name())
        assertTrue(csvText.contains("২৭-১১-২০২৬"))
        assertTrue(csvText.contains("১০০০"))
    }
}
