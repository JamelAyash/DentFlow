package com.example.util

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object ClinicDateUtils {
    private val isoDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd", Locale.US)

    private val dateTimeFormat: SimpleDateFormat
        get() = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)

    private val displayDayFormat: SimpleDateFormat
        get() = SimpleDateFormat("EEE d MMM", Locale.forLanguageTag("ar"))

    private val displayDayFormatEn: SimpleDateFormat
        get() = SimpleDateFormat("EEE d MMM", Locale.US)

    private val displayFullDateFormat: SimpleDateFormat
        get() = SimpleDateFormat("d MMMM yyyy", Locale.forLanguageTag("ar"))

    private val displayFullDateFormatEn: SimpleDateFormat
        get() = SimpleDateFormat("d MMMM yyyy", Locale.US)

    fun todayIso(): String = isoDateFormat.format(Date())

    fun offsetIso(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoDateFormat.format(cal.time)
    }

    fun formatDateTimeMillis(millis: Long, notRecordedLabel: String): String {
        if (millis <= 0L) return notRecordedLabel
        return dateTimeFormat.format(Date(millis))
    }

    fun formatArabicDateShort(isoDate: String, isAr: Boolean = true): String {
        val today = todayIso()
        val tomorrow = offsetIso(1)
        val yesterday = offsetIso(-1)
        return when (isoDate) {
            today -> if (isAr) "اليوم" else "Today"
            tomorrow -> if (isAr) "غداً" else "Tomorrow"
            yesterday -> if (isAr) "أمس" else "Yesterday"
            else -> try {
                val parsed = isoDateFormat.parse(isoDate)
                if (parsed != null) (if (isAr) displayDayFormat else displayDayFormatEn).format(parsed) else isoDate
            } catch (_: Exception) {
                isoDate
            }
        }
    }

    fun formatArabicDateLong(isoDate: String, isAr: Boolean = true): String {
        return try {
            val parsed = isoDateFormat.parse(isoDate)
            if (parsed != null) (if (isAr) displayFullDateFormat else displayFullDateFormatEn).format(parsed) else isoDate
        } catch (_: Exception) {
            isoDate
        }
    }

    fun formatTime12hAr(time24: String, isAr: Boolean = true): String {
        val parts = time24.split(":")
        if (parts.size != 2) return time24
        val hour = parts[0].toIntOrNull() ?: return time24
        val minute = parts[1].padStart(2, '0')
        val isPm = hour >= 12
        val hour12 = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val suffix = if (isAr) {
            if (isPm) "م" else "ص"
        } else {
            if (isPm) "PM" else "AM"
        }
        return "$hour12:$minute $suffix"
    }

    fun isDateInRange(isoDate: String, startIso: String, endIso: String): Boolean {
        if (isoDate.length < 10) return false
        return isoDate >= startIso && isoDate <= endIso
    }

    fun formatDurationMinutes(minutes: Long, isAr: Boolean): String {
        if (minutes < 60L) return if (isAr) "$minutes دقيقة" else "$minutes min"
        val h = minutes / 60L
        val m = minutes % 60L
        return if (isAr) "$h س و $m د" else "${h}h ${m}m"
    }
}

object SypFormatter {
    private val nf: NumberFormat
        get() = NumberFormat.getIntegerInstance(Locale.US)

    fun format(amountSyp: Long, isAr: Boolean = true): String =
        "${nf.format(amountSyp)} ${if (isAr) "ل.س" else "SYP"}"

    fun formatCompact(amountSyp: Long, isAr: Boolean = true): String {
        val abs = kotlin.math.abs(amountSyp)
        val sign = if (amountSyp < 0) "-" else ""
        return when {
            abs >= 1_000_000 -> {
                val m = abs / 1_000_000.0
                val rounded = if (m % 1.0 == 0.0) m.toLong().toString() else String.format(Locale.US, "%.1f", m)
                "$sign$rounded ${if (isAr) "مليون" else "M"}"
            }
            abs >= 1_000 -> "$sign${nf.format(abs / 1_000)}${if (isAr) " ألف" else "K"}"
            else -> "$sign$abs"
        }
    }
}
