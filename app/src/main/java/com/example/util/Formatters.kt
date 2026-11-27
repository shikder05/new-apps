package com.example.util

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import kotlin.math.abs

object Formatters {

    private val BENGALI_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val BENGALI_MONTHS = arrayOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val ENGLISH_MONTHS = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun toBengaliDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(BENGALI_DIGITS[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = BENGALI_DIGITS.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0'.code + idx).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun localizeDigits(input: String, language: String): String {
        return if (language == "bn") toBengaliDigits(input) else input
    }

    fun parseTakaToPoisha(raw: String): Long? {
        val cleaned = toAsciiDigits(raw)
            .replace("৳", "")
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            val poisha = bd.multiply(BigDecimal(100))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
            poisha
        } catch (_: Exception) {
            null
        }
    }

    fun formatPoishaForInput(poisha: Long): String {
        val absPoisha = abs(poisha)
        val taka = absPoisha / 100
        val rem = absPoisha % 100
        return if (rem == 0L) {
            taka.toString()
        } else {
            val dec = rem.toString().padStart(2, '0').trimEnd('0')
            "$taka.$dec"
        }
    }

    fun parseQuantityToMilli(raw: String): Long? {
        val cleaned = toAsciiDigits(raw)
            .replace(",", "")
            .replace(" ", "")
            .trim()
        if (cleaned.isEmpty()) return null
        return try {
            val bd = BigDecimal(cleaned)
            bd.multiply(BigDecimal(1000))
                .setScale(0, RoundingMode.HALF_UP)
                .longValueExact()
        } catch (_: Exception) {
            null
        }
    }

    fun formatQuantityMilli(milli: Long, language: String): String {
        val whole = milli / 1000
        val rem = abs(milli % 1000)
        val raw = if (rem == 0L) {
            whole.toString()
        } else {
            val frac = rem.toString().padStart(3, '0').trimEnd('0')
            "$whole.$frac"
        }
        return localizeDigits(raw, language)
    }

    fun formatQuantityForInput(milli: Long): String {
        val whole = milli / 1000
        val rem = abs(milli % 1000)
        return if (rem == 0L) whole.toString()
        else "$whole.${rem.toString().padStart(3, '0').trimEnd('0')}"
    }

    fun formatPoisha(
        poisha: Long,
        language: String,
        showSymbol: Boolean = true,
        showPlus: Boolean = false
    ): String {
        val sign = when {
            poisha < 0 -> "-"
            showPlus && poisha > 0 -> "+"
            else -> ""
        }
        val absVal = abs(poisha)
        val taka = absVal / 100
        val rem = absVal % 100

        val grouped = formatBangladeshiNumber(taka)
        val amountStr = if (rem == 0L) {
            grouped
        } else {
            "$grouped.${rem.toString().padStart(2, '0')}"
        }
        val withSymbol = if (showSymbol) "${sign}৳ $amountStr" else "$sign$amountStr"
        return localizeDigits(withSymbol, language)
    }

    fun formatBangladeshiNumber(value: Long): String {
        val s = abs(value).toString()
        if (s.length <= 3) return s
        val lastThree = s.takeLast(3)
        var rest = s.dropLast(3)
        val sb = StringBuilder()
        while (rest.length > 2) {
            sb.insert(0, "," + rest.takeLast(2))
            rest = rest.dropLast(2)
        }
        if (rest.isNotEmpty()) {
            sb.insert(0, rest)
        }
        return sb.toString() + "," + lastThree
    }

    fun formatDateShort(timestamp: Long, language: String): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val year = cal.get(Calendar.YEAR).toString()
        val formatted = "$day-$month-$year"
        return localizeDigits(formatted, language)
    }

    fun formatDateReadable(timestamp: Long, language: String): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val monthIdx = cal.get(Calendar.MONTH)
        val year = cal.get(Calendar.YEAR).toString()
        return if (language == "bn") {
            toBengaliDigits("$day ${BENGALI_MONTHS[monthIdx]} $year")
        } else {
            "$day ${ENGLISH_MONTHS[monthIdx]} $year"
        }
    }

    fun formatDateTime(timestamp: Long, language: String): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val year = cal.get(Calendar.YEAR).toString()
        val hour24 = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }.toString().padStart(2, '0')
        val amPm = if (language == "bn") {
            if (hour24 < 12) "সকাল" else if (hour24 < 17) "দুপুর" else if (hour24 < 20) "সন্ধ্যা" else "রাত"
        } else {
            if (hour24 < 12) "AM" else "PM"
        }
        val dateStr = localizeDigits("$day-$month-$year  $hour12:$min", language)
        return "$dateStr $amPm"
    }

    fun formatCsvDate(timestamp: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = timestamp }
        val day = cal.get(Calendar.DAY_OF_MONTH).toString().padStart(2, '0')
        val month = (cal.get(Calendar.MONTH) + 1).toString().padStart(2, '0')
        val year = cal.get(Calendar.YEAR).toString()
        val hour = cal.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
        val min = cal.get(Calendar.MINUTE).toString().padStart(2, '0')
        return "$day-$month-$year $hour:$min"
    }

    fun startOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfTodayMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun startOfWeekMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_WEEK, firstDayOfWeek)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfMonthMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfYearMillis(): Long {
        return Calendar.getInstance().apply {
            set(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun startOfDayMillis(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun endOfDayMillis(timestamp: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = timestamp
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 999)
        }.timeInMillis
    }

    fun hashPin(pin: String): String {
        val salted = "AmarHisab_OfflineSalt_2026:$pin"
        val digest = MessageDigest.getInstance("SHA-256").digest(salted.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(Locale.US, it) }
    }
}
