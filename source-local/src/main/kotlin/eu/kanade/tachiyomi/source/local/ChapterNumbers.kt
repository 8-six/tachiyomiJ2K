@file:Suppress("DEPRECATION") // chapter_number is deprecated in the ABI but still read by the host.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga

private const val KNOWN_NUMBER_SENTINEL = -2f
private const val UNKNOWN_BOUND = -1f
private const val EXTRA_FRACTION = .99f
private const val OMAKE_FRACTION = .98f
private const val SPECIAL_FRACTION = .97f
private const val ALPHA_OFFSET = 96
private const val DECIMAL_GROUP = 2
private const val ALPHA_GROUP = 3

/** Reads the chapter number from the chapter name. Same rules as the J2K local source, so numbers do not change. */
internal object ChapterNumbers {
    // Ch.xx: "Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation" is 4
    private val basic = Regex("""(?<=ch\.) *([0-9]+)(\.[0-9]+)?(\.?[a-z]+)?""")

    // One number in the name: "Bleach 567: Down With Snowwhite" is 567
    private val occurrence = Regex("""([0-9]+)(\.[0-9]+)?(\.?[a-z]+)?""")

    // The title was removed: "Solanin 028 Vol. 2" is 028
    private val withoutManga = Regex("""^([0-9]+)(\.[0-9]+)?(\.?[a-z]+)?""")

    // Volume and version tags: "Prison School 12 v.1 vol004 version1243 volume64" is 12
    private val unwanted = Regex("""(?<![a-z])(v|ver|vol|version|volume|season|s).?[0-9]+""")

    private val unwantedWhiteSpace = Regex("""(\s)(extra|special|omake)""")

    fun parse(
        chapter: SChapter,
        manga: SManga,
    ) {
        if (chapter.chapter_number == KNOWN_NUMBER_SENTINEL || chapter.chapter_number > UNKNOWN_BOUND) {
            return
        }

        val name = normalize(chapter.name)
        val withoutTitle = name.replace(oldValue = manga.originalTitle.lowercase(), newValue = "").trim()

        val match =
            basic.find(name)
                ?: occurrence.findAll(name).toList().singleOrNull()
                ?: withoutManga.find(withoutTitle)
                ?: occurrence.find(withoutTitle)

        if (match != null) {
            chapter.chapter_number = numberOf(match)
        }
    }

    private fun normalize(name: String): String {
        val lower = name.lowercase()
        val dotted = lower.replace(oldChar = ',', newChar = '.').replace(oldChar = '-', newChar = '.')
        val spaced =
            unwantedWhiteSpace.findAll(dotted).fold(dotted) { text, hit ->
                text.replace(oldValue = hit.value, newValue = hit.value.trim())
            }

        return unwanted.findAll(spaced).fold(spaced) { text, hit -> text.replace(oldValue = hit.value, newValue = "") }
    }

    private fun numberOf(match: MatchResult): Float {
        val initial = match.groups[1]?.run { value.toFloatOrNull() } ?: 0f

        return initial +
            fraction(decimal = match.groups[DECIMAL_GROUP]?.value, alpha = match.groups[ALPHA_GROUP]?.value)
    }

    private fun fraction(
        decimal: String?,
        alpha: String?,
    ): Float =
        when {
            !decimal.isNullOrEmpty() -> decimal.toFloat()
            alpha.isNullOrEmpty() -> 0f
            alpha.contains("extra") -> EXTRA_FRACTION
            alpha.contains("omake") -> OMAKE_FRACTION
            alpha.contains("special") -> SPECIAL_FRACTION
            else -> alphaFraction(alpha.removePrefix(".").first())
        }

    // x.a is x.1, x.b is x.2
    private fun alphaFraction(letter: Char): Float = "0.${letter.code - ALPHA_OFFSET}".toFloat()
}
