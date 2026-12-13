package com.example.util

import java.util.Calendar
import kotlin.math.abs
import kotlin.math.roundToLong

object BanglaFormatter {

    private val banglaDigits = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

    private val banglaMonths = arrayOf(
        "জানুয়ারি",
        "ফেব্রুয়ারি",
        "মার্চ",
        "এপ্রিল",
        "মে",
        "জুন",
        "জুলাই",
        "আগস্ট",
        "সেপ্টেম্বর",
        "অক্টোবর",
        "নভেম্বর",
        "ডিসেম্বর"
    )

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(banglaDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toAsciiDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            val idx = banglaDigits.indexOf(ch)
            if (idx >= 0) {
                sb.append(('0'.code + idx).toChar())
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun parseAmount(input: String): Double? {
        val cleaned = toAsciiDigits(input)
            .replace(",", "")
            .replace("৳", "")
            .trim()
        if (cleaned.isEmpty()) return null
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value > 0.0 && value.isFinite()) value else null
    }

    fun formatAmount(amount: Double): String {
        val isNegative = amount < 0
        val absVal = abs(amount)
        val roundedCents = (absVal * 100.0).roundToLong()
        val wholePart = roundedCents / 100
        val fractionalPart = (roundedCents % 100).toInt()

        val formattedWhole = formatSouthAsianInteger(wholePart)
        val asciiResult = if (fractionalPart == 0) {
            formattedWhole
        } else {
            val fracStr = fractionalPart.toString().padStart(2, '0').trimEnd('0')
            "$formattedWhole.$fracStr"
        }
        val prefix = if (isNegative) "-" else ""
        return toBanglaDigits("$prefix$asciiResult")
    }

    fun formatTaka(amount: Double): String {
        return "৳ ${formatAmount(amount)}"
    }

    private fun formatSouthAsianInteger(number: Long): String {
        val str = number.toString()
        if (str.length <= 3) return str
        val lastThree = str.takeLast(3)
        var remaining = str.dropLast(3)
        val groups = mutableListOf<String>()
        while (remaining.length > 2) {
            groups.add(0, remaining.takeLast(2))
            remaining = remaining.dropLast(2)
        }
        if (remaining.isNotEmpty()) {
            groups.add(0, remaining)
        }
        return groups.joinToString(",") + "," + lastThree
    }

    fun formatDateBangla(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        val day = cal.get(Calendar.DAY_OF_MONTH)
        val month = cal.get(Calendar.MONTH).coerceIn(0, 11)
        val year = cal.get(Calendar.YEAR)
        return toBanglaDigits("$day") + " " + banglaMonths[month] + " " + toBanglaDigits("$year")
    }

    fun isToday(millis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val cal1 = Calendar.getInstance().apply { timeInMillis = millis }
        val cal2 = Calendar.getInstance().apply { timeInMillis = nowMillis }
        return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
            cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
    }

    fun localMillisToUtcPickerMillis(localMillis: Long): Long {
        val localCal = Calendar.getInstance().apply { timeInMillis = localMillis }
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                localCal.get(Calendar.YEAR),
                localCal.get(Calendar.MONTH),
                localCal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
        }
        return utcCal.timeInMillis
    }

    fun utcPickerMillisToLocalMillis(utcMillis: Long): Long {
        val utcCal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = utcMillis
        }
        val localCal = Calendar.getInstance().apply {
            clear()
            set(
                utcCal.get(Calendar.YEAR),
                utcCal.get(Calendar.MONTH),
                utcCal.get(Calendar.DAY_OF_MONTH),
                12,
                0,
                0
            )
        }
        return localCal.timeInMillis
    }

    fun formatPhoneForDisplay(phone: String): String {
        return toBanglaDigits(phone.trim())
    }

    fun formatPhoneForWhatsApp(phone: String): String {
        val digitsOnly = toAsciiDigits(phone).filter { it.isDigit() }
        return when {
            digitsOnly.startsWith("880") -> digitsOnly
            digitsOnly.startsWith("01") && digitsOnly.length == 11 -> "88$digitsOnly"
            digitsOnly.startsWith("1") && digitsOnly.length == 10 -> "880$digitsOnly"
            else -> digitsOnly
        }
    }

    fun buildWhatsAppReminderMessage(customerName: String, dueAmount: Double): String {
        return if (dueAmount > 0.0) {
            "আসসালামু আলাইকুম $customerName, আমাদের দোকানে আপনার বর্তমান মোট বাকি ${formatTaka(dueAmount)}। অনুগ্রহ করে সুবিধামতো সময়ে পরিশোধ করলে খুশি হব। ধন্যবাদ।"
        } else {
            "আসসালামু আলাইকুম $customerName, আপনার কোনো বাকি নেই। আমাদের দোকানে কেনাকাটার জন্য ধন্যবাদ!"
        }
    }
}
