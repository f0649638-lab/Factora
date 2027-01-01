package com.example.core.common

import java.math.BigDecimal
import java.math.RoundingMode
import java.security.MessageDigest
import java.security.SecureRandom
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Calendar
import java.util.Locale

object MoneyFormatter {
    private val symbols = DecimalFormatSymbols(Locale.US).apply {
        groupingSeparator = ','
        decimalSeparator = '.'
    }

    fun format(
        amount: BigDecimal,
        currency: String = "تومان",
        usePersianDigits: Boolean = true,
        includeCurrency: Boolean = true,
    ): String {
        val scaled = if (amount.stripTrailingZeros().scale() <= 0) {
            amount.setScale(0, RoundingMode.HALF_UP)
        } else {
            amount.setScale(2, RoundingMode.HALF_UP)
        }
        val pattern = if (scaled.scale() == 0) "#,##0" else "#,##0.##"
        val raw = DecimalFormat(pattern, symbols).format(scaled)
        val localized = if (usePersianDigits) raw.toPersianDigits() else raw
        return if (includeCurrency) "$localized $currency" else localized
    }

    fun formatCompact(
        amount: BigDecimal,
        usePersianDigits: Boolean = true,
    ): String {
        val abs = amount.abs()
        val sign = if (amount.signum() < 0) "-" else ""
        val billion = BigDecimal("1000000000")
        val million = BigDecimal("1000000")
        val thousand = BigDecimal("1000")
        val raw = when {
            abs >= billion -> "${abs.divide(billion, 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()}B"
            abs >= million -> "${abs.divide(million, 1, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString()}M"
            abs >= thousand -> "${abs.divide(thousand, 0, RoundingMode.HALF_UP).toPlainString()}K"
            else -> abs.setScale(0, RoundingMode.HALF_UP).toPlainString()
        }
        val out = "$sign$raw"
        return if (usePersianDigits) out.toPersianDigits() else out
    }

    fun parseDecimal(input: String): BigDecimal? {
        val normalized = input.toEnglishDigits()
            .replace(",", "")
            .replace("٬", "")
            .trim()
        if (normalized.isEmpty()) return null
        return normalized.toBigDecimalOrNull()
    }
}

fun String.toPersianDigits(): String {
    val persian = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')
    val sb = StringBuilder(length)
    for (c in this) {
        if (c in '0'..'9') sb.append(persian[c - '0']) else sb.append(c)
    }
    return sb.toString()
}

fun String.toEnglishDigits(): String {
    val sb = StringBuilder(length)
    for (c in this) {
        when (c) {
            in '۰'..'۹' -> sb.append(('0' + (c - '۰')))
            in '٠'..'٩' -> sb.append(('0' + (c - '٠')))
            else -> sb.append(c)
        }
    }
    return sb.toString()
}

fun Number.formatFa(usePersianDigits: Boolean = true): String {
    val text = this.toString()
    return if (usePersianDigits) text.toPersianDigits() else text
}

/**
 * Pure Kotlin Gregorian -> Jalali (Solar Hijri) converter.
 */
object JalaliDateUtils {
    private val monthNames = arrayOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val weekDayNames = arrayOf(
        "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه", "شنبه"
    )

    private val shortWeekDayNames = arrayOf(
        "ی", "د", "س", "چ", "پ", "ج", "ش"
    )

    data class JalaliDate(val year: Int, val month: Int, val day: Int) {
        fun formatNumeric(usePersianDigits: Boolean = true): String {
            val s = String.format(Locale.US, "%04d/%02d/%02d", year, month, day)
            return if (usePersianDigits) s.toPersianDigits() else s
        }

        fun formatText(usePersianDigits: Boolean = true): String {
            val s = "$day ${monthNames[(month - 1).coerceIn(0, 11)]} $year"
            return if (usePersianDigits) s.toPersianDigits() else s
        }

        fun formatDayMonth(usePersianDigits: Boolean = true): String {
            val s = "$day ${monthNames[(month - 1).coerceIn(0, 11)]}"
            return if (usePersianDigits) s.toPersianDigits() else s
        }
    }

    fun fromMillis(millis: Long): JalaliDate {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatTodayWithWeekday(millis: Long = System.currentTimeMillis(), usePersianDigits: Boolean = true): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday
        val jalali = fromMillis(millis)
        val weekday = weekDayNames[dayOfWeek.coerceIn(0, 6)]
        val text = "امروز، $weekday ${jalali.formatText(false)}"
        return if (usePersianDigits) text.toPersianDigits() else text
    }

    fun weekdayLabel(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return weekDayNames[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    }

    fun shortWeekdayLabel(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return shortWeekDayNames[(cal.get(Calendar.DAY_OF_WEEK) - 1).coerceIn(0, 6)]
    }

    fun startOfDayMillis(millis: Long = System.currentTimeMillis()): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun daysAgoMillis(days: Int): Long {
        return Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, -days)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        var gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }
}

object SecurityUtils {
    fun generateSaltHex(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$pin".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, saltHex: String, expectedHash: String): Boolean {
        if (saltHex.isBlank() || expectedHash.isBlank()) return false
        val actual = hashPin(pin, saltHex)
        return MessageDigest.isEqual(actual.toByteArray(), expectedHash.toByteArray())
    }
}

object Validators {
    fun isValidPhone(phone: String): Boolean {
        val digits = phone.toEnglishDigits().filter { it.isDigit() }
        return digits.length in 7..15
    }

    fun isValidEmail(email: String): Boolean {
        if (email.isBlank()) return true
        return email.contains("@") && email.contains(".") && !email.contains(" ")
    }
}
