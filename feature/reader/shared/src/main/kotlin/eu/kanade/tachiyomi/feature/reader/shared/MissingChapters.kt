package eu.kanade.tachiyomi.feature.reader.shared

import eu.kanade.tachiyomi.core.domain.Chapter
import kotlin.math.floor

private val digit = Regex("""\d""")

// A leading merged chapter list or range such as "#001,#002" or "#005-#008" covers the numbers it names.
private val mergedChapterPrefix = Regex("""^\s*#(\d+(?:\.\d+)?)(?:\s*([,-])\s*#?\d+(?:\.\d+)?)+""")
private val number = Regex("""\d+(?:\.\d+)?""")

/**
 * J2K's `calculateChapterDifference`: how many whole chapter numbers lie between [lower] and [higher], 0 when either
 * has no recognized number or no digit in its title, minus the numbers a merged title covers.
 */
fun missingChapterCount(
    higher: Chapter,
    lower: Chapter,
): Int {
    val higherNumber = higher.recognizedNumber()
    val lowerNumber = lower.recognizedNumber()

    return if (higherNumber == null || lowerNumber == null) {
        0
    } else {
        val gap = (floor(higherNumber) - floor(lowerNumber) - 1).toInt()
        val covered = mergedNumbers(lower.title) + mergedNumbers(higher.title)

        when {
            gap <= 0 -> {
                0
            }

            covered.isEmpty() -> {
                gap
            }

            else -> {
                (floor(lowerNumber).toInt() + 1..<floor(higherNumber).toInt()).count { chapter ->
                    covered.none { numbers -> chapter.toDouble() in numbers }
                }
            }
        }
    }
}

private fun Chapter.recognizedNumber(): Double? =
    chapterNumber?.takeIf { value -> value >= 0 && digit.containsMatchIn(title) }

// Ranges, not their numbers: a date after the dash would name twenty million chapters.
private fun mergedNumbers(title: String): List<ClosedRange<Double>> {
    val match = mergedChapterPrefix.find(title)
    val numbers = match?.let { found -> number.findAll(found.value).map { it.value.toDouble() }.toList() }.orEmpty()

    return when {
        match == null || numbers.size < 2 -> emptyList()
        match.groupValues[2] == "-" -> listOf(floor(numbers.min())..floor(numbers.max()))
        else -> numbers.map { covered -> covered..covered }
    }
}
