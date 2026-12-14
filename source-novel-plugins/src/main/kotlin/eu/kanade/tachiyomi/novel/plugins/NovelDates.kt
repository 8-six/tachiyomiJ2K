package eu.kanade.tachiyomi.novel.plugins

import java.text.ParsePosition
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Plugins give chapter dates as free text. Reads the common shapes; anything else is 0 (no date). */
object NovelDates {
    private const val MAX_TEXT_LENGTH = 128
    private const val SECONDS_MILLIS_THRESHOLD = 100_000_000_000L
    private const val MILLIS_PER_SECOND = 1_000L
    private const val MILLIS_PER_DAY = 86_400_000L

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

    private val relative =
        Regex("""(\d+)\s*(second|sec|minute|min|hour|hr|day|week|month|year)s?\s+ago""", RegexOption.IGNORE_CASE)

    fun parse(
        text: String?,
        now: Long = System.currentTimeMillis(),
    ): Long {
        val value = text?.trim().orEmpty()

        if (value.isEmpty() || value.length > MAX_TEXT_LENGTH) return 0L
        return parseEpoch(value) ?: parseRelative(value, now) ?: parseKeyword(value, now) ?: parsePatterns(value) ?: 0L
    }

    private fun parseEpoch(value: String): Long? =
        value.toLongOrNull()?.let { timestamp ->
            if (timestamp < SECONDS_MILLIS_THRESHOLD) timestamp * MILLIS_PER_SECOND else timestamp
        }

    private fun parseRelative(
        value: String,
        now: Long,
    ): Long? {
        val (amount, unit) =
            relative.find(value)?.let(::parseRelativeParts) ?: return null
        val field =
            when (unit.lowercase(Locale.ROOT)) {
                "second", "sec" -> Calendar.SECOND
                "minute", "min" -> Calendar.MINUTE
                "hour", "hr" -> Calendar.HOUR_OF_DAY
                "day" -> Calendar.DAY_OF_YEAR
                "week" -> Calendar.WEEK_OF_YEAR
                "month" -> Calendar.MONTH
                else -> Calendar.YEAR
            }

        val calendar = Calendar.getInstance()

        calendar.timeInMillis = now
        calendar.add(field, -amount)

        return calendar.timeInMillis
    }

    private fun parseRelativeParts(match: MatchResult): Pair<Int, String>? {
        val amount = match.groupValues[1].toIntOrNull() ?: return null

        return amount to match.groupValues[2]
    }

    private fun parseKeyword(
        value: String,
        now: Long,
    ): Long? =
        when {
            value.equals("today", ignoreCase = true) -> now
            value.equals("yesterday", ignoreCase = true) -> now - MILLIS_PER_DAY
            else -> null
        }

    private fun parsePatterns(value: String): Long? {
        for (pattern in patterns) {
            val format = SimpleDateFormat(pattern, Locale.ENGLISH).apply { isLenient = false }
            val position = ParsePosition(0)
            val date = format.parse(value, position) ?: continue

            if (position.index == value.length) return date.time
        }

        return null
    }
}
