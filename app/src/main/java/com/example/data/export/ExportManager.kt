package com.example.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.repository.BackupPayload
import com.example.util.Formatters
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.InputStream
import java.io.OutputStream

data class ExportTableRow(
    val date: String,
    val details: String,
    val typeLabel: String,
    val amount: String
)

data class ExportSummaryItem(
    val label: String,
    val value: String
)

object ExportManager {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val backupAdapter = moshi.adapter(BackupPayload::class.java).indent("  ")

    fun writeBackupJson(outputStream: OutputStream, payload: BackupPayload) {
        val json = backupAdapter.toJson(payload)
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            writer.write(json)
        }
    }

    fun parseBackupJson(inputStream: InputStream): BackupPayload? {
        return try {
            val json = inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            if (json.isBlank()) null else backupAdapter.fromJson(json)
        } catch (_: Exception) {
            null
        }
    }

    fun writeCsv(
        outputStream: OutputStream,
        headers: List<String>,
        rows: List<List<String>>
    ) {
        outputStream.bufferedWriter(Charsets.UTF_8).use { writer ->
            // UTF-8 BOM for Excel compatibility with Bengali text
            writer.write("\uFEFF")
            writer.appendLine(headers.joinToString(",") { escapeCsv(it) })
            rows.forEach { row ->
                writer.appendLine(row.joinToString(",") { escapeCsv(it) })
            }
        }
    }

    private fun escapeCsv(value: String): String {
        val sanitized = value.replace("\r\n", " ").replace("\n", " ")
        return if (sanitized.contains(",") || sanitized.contains("\"")) {
            "\"${sanitized.replace("\"", "\"\"")}\""
        } else {
            sanitized
        }
    }

    fun writeReportPdf(
        outputStream: OutputStream,
        context: Context,
        language: String,
        reportTitle: String,
        periodLabel: String,
        summaryItems: List<ExportSummaryItem>,
        rows: List<ExportTableRow>
    ) {
        val pdfDocument = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842
        val margin = 36f
        val contentWidth = pageWidth - margin * 2

        val customTypeface: Typeface = try {
            val fontRes = if (language == "bn") R.font.noto_sans_bengali else R.font.plus_jakarta_sans
            ResourcesCompat.getFont(context, fontRes) ?: Typeface.DEFAULT
        } catch (_: Exception) {
            Typeface.DEFAULT
        }

        val headerBgPaint = Paint().apply { color = Color.rgb(13, 27, 42) }
        val accentPaint = Paint().apply { color = Color.rgb(5, 150, 105) }
        val cardBgPaint = Paint().apply { color = Color.rgb(241, 245, 249) }
        val rowAltPaint = Paint().apply { color = Color.rgb(248, 250, 252) }
        val dividerPaint = Paint().apply {
            color = Color.rgb(203, 213, 225)
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(customTypeface, Typeface.BOLD)
            color = Color.WHITE
            textSize = 18f
        }
        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = customTypeface
            color = Color.rgb(209, 250, 229)
            textSize = 10.5f
        }
        val sectionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(customTypeface, Typeface.BOLD)
            color = Color.rgb(13, 27, 42)
            textSize = 12f
        }
        val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = customTypeface
            color = Color.rgb(30, 41, 59)
            textSize = 9.5f
        }
        val boldBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = Typeface.create(customTypeface, Typeface.BOLD)
            color = Color.rgb(15, 23, 42)
            textSize = 9.5f
        }
        val mutedPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = customTypeface
            color = Color.rgb(100, 116, 139)
            textSize = 8.5f
        }

        var pageNumber = 1
        var page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas: Canvas = page.canvas

        fun drawHeader(c: Canvas): Float {
            c.drawRect(0f, 0f, pageWidth.toFloat(), 88f, headerBgPaint)
            c.drawRect(0f, 84f, pageWidth.toFloat(), 88f, accentPaint)
            c.drawText(context.getString(R.string.app_name), margin, 34f, titlePaint)
            c.drawText("$reportTitle  •  $periodLabel", margin, 56f, subtitlePaint)
            val generatedText = "${context.getString(R.string.pdf_generated_on)}: ${
                Formatters.formatDateTime(System.currentTimeMillis(), language)
            }"
            c.drawText(generatedText, margin, 73f, subtitlePaint)
            return 108f
        }

        var y = drawHeader(canvas)

        // Summary boxes (2 per row)
        if (summaryItems.isNotEmpty()) {
            val boxW = (contentWidth - 12f) / 2f
            val boxH = 44f
            summaryItems.chunked(2).forEach { pair ->
                if (y + boxH + 16f > pageHeight - margin) {
                    pdfDocument.finishPage(page)
                    pageNumber++
                    page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = drawHeader(canvas)
                }
                pair.forEachIndexed { idx, item ->
                    val left = margin + idx * (boxW + 12f)
                    canvas.drawRoundRect(left, y, left + boxW, y + boxH, 8f, 8f, cardBgPaint)
                    canvas.drawText(truncateText(item.label, mutedPaint, boxW - 16f), left + 10f, y + 16f, mutedPaint)
                    canvas.drawText(truncateText(item.value, boldBodyPaint, boxW - 16f), left + 10f, y + 33f, boldBodyPaint)
                }
                y += boxH + 10f
            }
            y += 8f
        }

        // Table Header
        val colDateX = margin + 4f
        val colTitleX = margin + 88f
        val colTypeX = margin + 318f
        val colAmountEndX = pageWidth - margin - 4f

        fun drawTableHeader(c: Canvas, topY: Float): Float {
            c.drawRect(margin, topY, pageWidth - margin, topY + 24f, headerBgPaint)
            val headerTextPaint = Paint(boldBodyPaint).apply { color = Color.WHITE }
            c.drawText(context.getString(R.string.pdf_col_date), colDateX, topY + 16f, headerTextPaint)
            c.drawText(context.getString(R.string.pdf_col_title), colTitleX, topY + 16f, headerTextPaint)
            c.drawText(context.getString(R.string.pdf_col_type), colTypeX, topY + 16f, headerTextPaint)
            val amtHeader = context.getString(R.string.pdf_col_amount)
            val amtWidth = headerTextPaint.measureText(amtHeader)
            c.drawText(amtHeader, colAmountEndX - amtWidth, topY + 16f, headerTextPaint)
            return topY + 26f
        }

        if (rows.isNotEmpty()) {
            y = drawTableHeader(canvas, y)
            rows.forEachIndexed { index, row ->
                if (y + 24f > pageHeight - margin - 20f) {
                    pdfDocument.finishPage(page)
                    pageNumber++
                    page = pdfDocument.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                    canvas = page.canvas
                    y = drawHeader(canvas)
                    y = drawTableHeader(canvas, y)
                }
                if (index % 2 == 1) {
                    canvas.drawRect(margin, y, pageWidth - margin, y + 22f, rowAltPaint)
                }
                canvas.drawText(truncateText(row.date, bodyPaint, 78f), colDateX, y + 15f, bodyPaint)
                canvas.drawText(truncateText(row.details, bodyPaint, 222f), colTitleX, y + 15f, bodyPaint)
                canvas.drawText(truncateText(row.typeLabel, mutedPaint, 100f), colTypeX, y + 15f, mutedPaint)
                val amtW = boldBodyPaint.measureText(row.amount)
                canvas.drawText(row.amount, colAmountEndX - amtW, y + 15f, boldBodyPaint)
                canvas.drawLine(margin, y + 22f, pageWidth - margin, y + 22f, dividerPaint)
                y += 22f
            }
        } else {
            canvas.drawText(context.getString(R.string.no_data), margin, y + 20f, sectionPaint)
        }

        pdfDocument.finishPage(page)
        outputStream.use { pdfDocument.writeTo(it) }
        pdfDocument.close()
    }

    private fun truncateText(text: String, paint: Paint, maxWidth: Float): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end) + "…"
    }
}
