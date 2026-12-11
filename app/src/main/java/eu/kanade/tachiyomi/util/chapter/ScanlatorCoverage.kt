package eu.kanade.tachiyomi.util.chapter

import eu.kanade.tachiyomi.data.database.models.Chapter

// 8SIX -->

/** How much of a series one scanlator group covers. */
data class ScanlatorStats(
    val name: String,
    /** Distinct recognized chapter numbers the group has. */
    val count: Int,
    /** Those numbers as runs, like "1–12, 15, 20–24". */
    val ranges: String,
)

object ScanlatorCoverage {
    /** Distinct recognized chapter numbers per scanlator group; a chapter with several groups counts for each. */
    fun numbersByScanlator(chapters: List<Chapter>): Map<String, Set<Float>> {
        val result = HashMap<String, MutableSet<Float>>()
        for (chapter in chapters) {
            if (!chapter.isRecognizedNumber) continue
            for (group in ChapterUtil.getScanlators(chapter.scanlator)) {
                result.getOrPut(group) { HashSet() }.add(chapter.chapter_number)
            }
        }
        return result
    }

    fun stats(chapters: List<Chapter>): Map<String, ScanlatorStats> =
        numbersByScanlator(chapters).mapValues { (name, numbers) ->
            ScanlatorStats(name, numbers.size, ranges(numbers))
        }

    /**
     * The order groups are preferred in: the user's priority first, then the groups that cover the
     * most chapters, then by name so the order is stable.
     */
    fun order(
        scanlators: Collection<String>,
        priority: List<String>,
        counts: Map<String, Int>,
    ): List<String> {
        val ranked = priority.filter { it in scanlators }
        val rest =
            scanlators
                .filter { it !in ranked }
                .sortedWith(compareByDescending<String> { counts[it] ?: 0 }.thenBy { it.lowercase() })
        return ranked + rest
    }

    /** Collapses whole numbers that follow each other into runs; decimal chapters such as 10.5 stand alone. */
    fun ranges(numbers: Collection<Float>): String {
        val sorted = numbers.sorted()
        if (sorted.isEmpty()) return ""
        val parts = mutableListOf<String>()
        var start = sorted.first()
        var previous = start

        fun close() {
            parts += if (start == previous) format(start) else "${format(start)}–${format(previous)}"
        }
        for (number in sorted.drop(1)) {
            val continues = isWhole(previous) && isWhole(number) && number - previous == 1f
            if (!continues) {
                close()
                start = number
            }
            previous = number
        }
        close()
        return parts.joinToString(", ")
    }

    private fun isWhole(number: Float) = number % 1f == 0f

    private fun format(number: Float): String = if (isWhole(number)) number.toLong().toString() else number.toString()
}
// 8SIX <--
