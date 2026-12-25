package eu.kanade.tachiyomi.domain.chapter

/**
 * J2K's `ChapterRecognition`: reads the number of a chapter from its name, for the many sources that send none. The
 * local source has the same rules over the extension classes, which this module must not know.
 */
object ChapterNumberRecognition {
    // Ch.xx: "Mokushiroku Alice Vol.1 Ch. 4: Misrepresentation" is 4.
    private val basic = Regex("""(?<=ch\.) *([0-9]+)(\.[0-9]+)?(\.?[a-z]+)?""")

    // One number in the name: "Bleach 567: Down With Snowwhite" is 567.
    private val occurrence = Regex("""([0-9]+)(\.[0-9]+)?(\.?[a-z]+)?""")

    // Volume and version tags: "Prison School 12 v.1 vol004 version1243 volume64" is 12.
    private val unwanted = Regex("""(?<![a-z])(v|ver|vol|version|volume|season|s).?[0-9]+""")

    private val spacedSuffix = Regex("""\s(extra|special|omake)""")

    private const val DECIMAL_GROUP = 2
    private const val ALPHA_GROUP = 3

    /** The number in [chapterName] of a work called [workTitle], or null when it names none. */
    fun recognize(
        chapterName: String,
        workTitle: String,
    ): Double? {
        val name =
            chapterName
                .lowercase()
                .replace(oldChar = ',', newChar = '.')
                .replace(oldChar = '-', newChar = '.')
                .replace(regex = spacedSuffix, replacement = "$1")
                .replace(regex = unwanted, replacement = "")

        // "Solanin 2 028" of "Solanin 2" is 028.
        val withoutTitle = name.replace(oldValue = workTitle.lowercase(), newValue = "").trim()
        val match =
            basic.find(name)
                ?: occurrence
                    .findAll(name)
                    .take(2)
                    .toList()
                    .singleOrNull()
                ?: occurrence.find(withoutTitle)

        return match?.let(::numberOf)
    }

    // Joined as text, so 100 and .3 are 100.3 and equal what a source sends as "100.3".
    private fun numberOf(match: MatchResult): Double? {
        val decimal = match.groups[DECIMAL_GROUP]?.value ?: suffixDecimal(match.groups[ALPHA_GROUP]?.value)

        return (match.groupValues[1] + decimal).toDoubleOrNull()
    }

    private fun suffixDecimal(suffix: String?): String =
        when {
            suffix == null -> ""

            "extra" in suffix -> ".99"

            "omake" in suffix -> ".98"

            "special" in suffix -> ".97"

            // 12a is 12.1, 12b is 12.2.
            else -> ".${suffix.removePrefix(".").first() - 'a' + 1}"
        }
}
