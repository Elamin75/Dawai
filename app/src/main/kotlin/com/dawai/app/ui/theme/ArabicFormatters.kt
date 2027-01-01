package com.dawai.app.ui.theme

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

object ArabicFormatters {

    private val arabicLocale = Locale.forLanguageTag("ar")

    fun formatMinutesArabic(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val hour24 = normalized / 60
        val minute = normalized % 60
        val isPm = hour24 >= 12
        val hour12 = when {
            hour24 == 0 -> 12
            hour24 > 12 -> hour24 - 12
            else -> hour24
        }
        val period = if (isPm) "مساءً" else "صباحاً"
        val paddedHour = hour12.toString().padStart(2, '0')
        val paddedMin = minute.toString().padStart(2, '0')
        return "$paddedHour:$paddedMin $period"
    }

    fun formatTimeCsvStringArabic(hhmm: String): String {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return hhmm
        val h = parts[0].toIntOrNull() ?: return hhmm
        val m = parts[1].toIntOrNull() ?: return hhmm
        return formatMinutesArabic(h * 60 + m)
    }

    fun formatMinutesTo24h(totalMinutes: Int): String {
        val normalized = ((totalMinutes % 1440) + 1440) % 1440
        val h = normalized / 60
        val m = normalized % 60
        return "%02d:%02d".format(Locale.US, h, m)
    }

    fun parse24hToMinutes(hhmm: String): Int? {
        val parts = hhmm.trim().split(":")
        if (parts.size != 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatTodayHeaderArabic(date: LocalDate = LocalDate.now()): String {
        return runCatching {
            date.format(DateTimeFormatter.ofPattern("EEEE، d MMMM", arabicLocale))
        }.getOrDefault(date.toString())
    }

    fun formatDurationArabic(days: Int): String = when {
        days <= 0 -> "علاج مستمر"
        days == 1 -> "يوم واحد"
        days == 2 -> "يومان"
        days in 3..10 -> "$days أيام"
        else -> "$days يوماً"
    }
}
