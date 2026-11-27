package com.example.util

import android.content.Context
import android.content.res.Configuration
import com.example.R
import java.util.Locale

object LocaleHelper {

    fun createLocalizedContext(base: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun accountTypeLabelRes(type: String): Int = when (type) {
        "CASH" -> R.string.at_cash
        "BANK" -> R.string.at_bank
        "BKASH" -> R.string.at_bkash
        "NAGAD" -> R.string.at_nagad
        "ROCKET" -> R.string.at_rocket
        else -> R.string.at_other
    }

    fun personTxTypeLabelRes(type: String): Int = when (type) {
        "MONEY_GIVEN" -> R.string.pt_money_given
        "MONEY_RECEIVED" -> R.string.pt_money_received
        "LENT_MONEY" -> R.string.pt_lent_money
        "BORROWED_MONEY" -> R.string.pt_borrowed_money
        "PARTIAL_PAYMENT" -> R.string.pt_partial_payment
        "FULL_PAYMENT" -> R.string.pt_full_payment
        else -> R.string.pt_adjustment
    }

    fun shopPaymentTypeLabelRes(type: String): Int = when (type) {
        "PARTIAL_PAYMENT" -> R.string.sp_partial
        "FULL_PAYMENT" -> R.string.sp_full
        "DISCOUNT" -> R.string.sp_discount
        else -> R.string.sp_return_adj
    }

    fun accountTxTypeLabelRes(type: String): Int = when (type) {
        "DEPOSIT" -> R.string.acc_op_deposit
        "WITHDRAW" -> R.string.acc_op_withdraw
        "TRANSFER" -> R.string.acc_op_transfer
        "ADD_MONEY" -> R.string.acc_op_add_money
        else -> R.string.acc_op_remove_money
    }

    fun categoryLabel(context: Context, code: String, customName: String, isCustom: Boolean): String {
        if (isCustom && customName.isNotBlank()) return customName
        val resId = when (code) {
            "SALARY" -> R.string.cat_salary
            "BUSINESS" -> R.string.cat_business
            "PERSONAL" -> R.string.cat_personal
            "RECEIVED_MONEY" -> R.string.cat_received_money
            "OTHER_INCOME" -> R.string.cat_other_income
            "FOOD" -> R.string.cat_food
            "SHOPPING" -> R.string.cat_shopping
            "TRANSPORT" -> R.string.cat_transport
            "RENT" -> R.string.cat_rent
            "ELECTRICITY" -> R.string.cat_electricity
            "INTERNET" -> R.string.cat_internet
            "MEDICAL" -> R.string.cat_medical
            "FAMILY" -> R.string.cat_family
            "EDUCATION" -> R.string.cat_education
            "ENTERTAINMENT" -> R.string.cat_entertainment
            "OTHER_EXPENSE" -> R.string.cat_other_expense
            else -> null
        }
        return if (resId != null) context.getString(resId) else customName.ifBlank { code }
    }

    fun accountDisplayName(context: Context, name: String, isDefaultCash: Boolean): String {
        return if (isDefaultCash && name == DEFAULT_CASH_SENTINEL) {
            context.getString(R.string.default_cash_account_name)
        } else {
            name
        }
    }

    fun unitLabel(context: Context, unitCode: String): String {
        val resId = when (unitCode.uppercase(Locale.US)) {
            "KG" -> R.string.unit_kg
            "LITER" -> R.string.unit_liter
            "PCS" -> R.string.unit_pcs
            "PACKET" -> R.string.unit_packet
            "GRAM" -> R.string.unit_gram
            "DOZEN" -> R.string.unit_dozen
            else -> null
        }
        return if (resId != null) context.getString(resId) else unitCode
    }

    const val DEFAULT_CASH_SENTINEL = "__DEFAULT_CASH__"
}
