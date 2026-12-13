package eu.kanade.tachiyomi.novel.plugin

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

// 8SIX -->

/** Plugins give chapter dates as free text. Reads the common shapes; anything else is 0 (no date). */
object NovelDates {
    private val patterns =
        listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
            "yyyy-MM-dd'T'HH:mm:ssXXX",
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd HH:mm:ss",
            "yyyy-MM-dd HH:mm",
            "yyyy-MM-dd",
            "yyyy/MM/dd HH:mm",
            "yyyy/MM/dd",
            "dd/MM/yyyy HH:mm",
            "dd/MM/yyyy",
            "dd.MM.yyyy HH:mm",
            "dd.MM.yyyy",
            "MMMM d, yyyy",
            "MMM d, yyyy",
            "d MMMM yyyy",
            "d MMM yyyy",
        )

    private val relative = Regex("""(\d+)\s*(second|sec|minute|min|hour|hr|day|week|month|year)s?\s+ago""", RegexOption.IGNORE_CASE)

    fun parse(
        text: String?,
        now: Long = System.currentTimeMillis(),
    ): Long {
        val value = text?.trim().orEmpty()
        if (value.isEmpty()) return 0L
        value.toLongOrNull()?.let { return if (it < 100_000_000_000L) it * 1000 else it }
        relative.find(value)?.let { match ->
            val amount = match.groupValues[1].toInt()
            val field =
                when (match.groupValues[2].lowercase()) {
                    "second", "sec" -> Calendar.SECOND
                    "minute", "min" -> Calendar.MINUTE
                    "hour", "hr" -> Calendar.HOUR_OF_DAY
                    "day" -> Calendar.DAY_OF_YEAR
                    "week" -> Calendar.WEEK_OF_YEAR
                    "month" -> Calendar.MONTH
                    else -> Calendar.YEAR
                }
            return Calendar
                .getInstance()
                .apply {
                    timeInMillis = now
                    add(field, -amount)
                }.timeInMillis
        }
        if (value.equals("today", ignoreCase = true)) return now
        if (value.equals("yesterday", ignoreCase = true)) return now - 86_400_000L
        for (pattern in patterns) {
            val format = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }
            val position = java.text.ParsePosition(0)
            val date = format.parse(value, position) ?: continue
            if (position.index == value.length) return date.time
        }
        return 0L
    }
}
// 8SIX <--
