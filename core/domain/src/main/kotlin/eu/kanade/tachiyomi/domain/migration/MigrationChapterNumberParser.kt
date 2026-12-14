package eu.kanade.tachiyomi.domain.migration

import java.util.Locale

object MigrationChapterNumberParser {
    private const val FRACTION_DIGITS = 3
    private const val FRACTION_PADDING = "000"
    private const val ALPHA_SMALL_FACTOR = 100
    private const val ALPHA_LARGE_FACTOR = 10
    private const val ALPHA_SINGLE_DIGIT_LIMIT = 9
    private const val ALPHA_MAX_OFFSET = 26
    private const val EXTRA_FRACTION = 990
    private const val OMAKE_FRACTION = 980
    private const val SPECIAL_FRACTION = 970

    private val WHITESPACE_BEFORE_TAG = Regex("""(\s)(extra|special|omake)""")
    private val VOLUME_TAG = Regex("""(?<![a-z])(?:v|ver|vol|version|volume|season|s)\.?\s*[0-9]+""")
    private val CHAPTER_MARKER =
        Regex(
            """(?<![a-z])(?:chapter|chap|ch|capitulo|capítulo|cap)\.?\s*([0-9]+)(?:\.([0-9]+))?((?:\.)?[a-z]+)?""",
        )
    private val OCCURRENCE = Regex("""([0-9]+)(?:\.([0-9]+))?((?:\.)?[a-z]+)?""")
    private val LEADING_NUMBER = Regex("""^([0-9]+)(?:\.([0-9]+))?((?:\.)?[a-z]+)?""")

    fun parse(title: String): MigrationChapterNumber? {
        val prepared = prepare(title)
        val match =
            CHAPTER_MARKER.find(prepared)
                ?: singleOccurrence(prepared)
                ?: LEADING_NUMBER.find(prepared)

        return match?.let(::toNumber)
    }

    private fun prepare(title: String): String {
        val lowered =
            title
                .lowercase(Locale.ROOT)
                .replace(oldValue = ",", newValue = ".")
                .replace(oldValue = "-", newValue = ".")
        val joinedTags =
            WHITESPACE_BEFORE_TAG.replace(input = lowered) { match -> match.groupValues[2] }

        return VOLUME_TAG.replace(input = joinedTags, replacement = "").trim()
    }

    private fun singleOccurrence(text: String): MatchResult? = OCCURRENCE.findAll(text).singleOrNull()

    private fun toNumber(match: MatchResult): MigrationChapterNumber? {
        val whole = match.groupValues[1].toIntOrNull() ?: return null
        val decimal = match.groups[2]?.value
        val alpha = match.groups[3]?.value
        val fraction =
            when {
                !decimal.isNullOrEmpty() -> decimalFraction(decimal)
                !alpha.isNullOrEmpty() -> alphaFraction(alpha)
                else -> 0
            }

        return MigrationChapterNumber(whole = whole, fraction = fraction)
    }

    private fun decimalFraction(digits: String): Int {
        val padded = (digits + FRACTION_PADDING).take(FRACTION_DIGITS)

        return padded.toIntOrNull() ?: 0
    }

    private fun alphaFraction(rawAlpha: String): Int {
        val alpha = rawAlpha.removePrefix(".").lowercase(Locale.ROOT)

        return when {
            alpha.contains("extra") -> EXTRA_FRACTION
            alpha.contains("omake") -> OMAKE_FRACTION
            alpha.contains("special") -> SPECIAL_FRACTION
            else -> letterFraction(alpha)
        }
    }

    private fun letterFraction(alpha: String): Int {
        val first = alpha.firstOrNull() ?: return 0
        val offset = first.code - 'a'.code + 1

        return when {
            offset !in 1..ALPHA_MAX_OFFSET -> 0
            offset <= ALPHA_SINGLE_DIGIT_LIMIT -> offset * ALPHA_SMALL_FACTOR
            else -> offset * ALPHA_LARGE_FACTOR
        }
    }
}
