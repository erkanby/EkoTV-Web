package com.example.ui.components

import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

object FormatUtils {
    private val trLocale = Locale("tr", "TR")

    fun formatDuration(ms: Long): String {
        val safe = ms.coerceAtLeast(0L)
        val totalSeconds = safe / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatRelativeTimeTr(timestamp: Timestamp?): String {
        if (timestamp == null) return "Az önce"
        val nowMs = System.currentTimeMillis()
        val diffMs = abs(nowMs - timestamp.toDate().time)
        val minutes = TimeUnit.MILLISECONDS.toMinutes(diffMs)
        val hours = TimeUnit.MILLISECONDS.toHours(diffMs)
        val days = TimeUnit.MILLISECONDS.toDays(diffMs)
        return when {
            minutes < 1 -> "Az önce"
            minutes < 60 -> "$minutes dk önce"
            hours < 24 -> "$hours sa önce"
            days < 7 -> "$days gün önce"
            else -> "$days gün önce"
        }
    }

    fun formatEpgTime(timestampMs: Long, rawFallback: String = ""): String {
        if (timestampMs > 0L) {
            return SimpleDateFormat("HH:mm", trLocale).format(Date(timestampMs))
        }
        val match = Regex("""(\d{2}:\d{2})""").find(rawFallback)
        return match?.groupValues?.getOrNull(1).orEmpty()
    }

    fun formatEpgDayKey(timestampMs: Long): String {
        if (timestampMs <= 0L) return ""
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(timestampMs))
    }

    fun formatEpgDayHeaderTr(timestampMs: Long, nowMs: Long): String {
        if (timestampMs <= 0L) return ""
        val target = Calendar.getInstance().apply { timeInMillis = timestampMs }
        val today = Calendar.getInstance().apply { timeInMillis = nowMs }
        val targetDayOfYear = target.get(Calendar.YEAR) * 1000 + target.get(Calendar.DAY_OF_YEAR)
        val todayDayOfYear = today.get(Calendar.YEAR) * 1000 + today.get(Calendar.DAY_OF_YEAR)
        val dateText = SimpleDateFormat("d MMMM EEEE", trLocale).format(Date(timestampMs))
        return when (targetDayOfYear - todayDayOfYear) {
            0 -> "Bugün • $dateText"
            -1 -> "Dün • $dateText"
            1 -> "Yarın • $dateText"
            else -> dateText.replaceFirstChar { if (it.isLowerCase()) it.titlecase(trLocale) else it.toString() }
        }
    }

    fun formatTiviMateDateTime(timestampMs: Long): String {
        val raw = SimpleDateFormat("d MMMM EEE HH:mm", trLocale).format(Date(timestampMs))
        return raw.replace(".", "")
    }

    fun formatDurationHumanTr(rawDuration: String): String {
        val trimmed = rawDuration.trim()
        if (trimmed.isBlank()) return ""
        val hms = Regex("""^(\d{1,2}):(\d{2})(?::(\d{2}))?$""").matchEntire(trimmed)
        if (hms != null) {
            val h = hms.groupValues[1].toIntOrNull() ?: 0
            val m = hms.groupValues[2].toIntOrNull() ?: 0
            return when {
                h > 0 && m > 0 -> "${h}sa ${m}dk"
                h > 0 -> "${h}sa"
                m > 0 -> "${m}dk"
                else -> trimmed
            }
        }
        val onlyMinutes = trimmed.toIntOrNull()
        if (onlyMinutes != null && onlyMinutes > 0) {
            val h = onlyMinutes / 60
            val m = onlyMinutes % 60
            return when {
                h > 0 && m > 0 -> "${h}sa ${m}dk"
                h > 0 -> "${h}sa"
                else -> "${m}dk"
            }
        }
        return trimmed
    }

    fun initials(title: String): String {
        val words = title.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        return when {
            words.isEmpty() -> "TV"
            words.size == 1 -> words[0].take(2).uppercase()
            else -> "${words[0].first()}${words[1].first()}".uppercase()
        }
    }
}
