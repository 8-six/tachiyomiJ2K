package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.Chapter

object ScanlatorCoverage {
    fun numbersByScanlator(chapters: List<Chapter>): Map<String, Set<Double>> {
        val result = linkedMapOf<String, MutableSet<Double>>()

        for (chapter in chapters) {
            val number = recognizedNumber(chapter) ?: continue

            for (group in LibrarySmartMerge.scanlators(chapter.scanlator)) {
                result.getOrPut(group) { linkedSetOf() }.add(number)
            }
        }

        return result
    }

    fun stats(chapters: List<Chapter>): Map<String, ScanlatorStats> =
        numbersByScanlator(chapters).mapValues { (name, numbers) ->
            ScanlatorStats(name = name, count = numbers.size, ranges = ranges(numbers))
        }

    fun order(
        scanlators: Collection<String>,
        priority: List<String>,
        counts: Map<String, Int>,
    ): List<String> {
        val ranked = priority.filter { name -> name in scanlators }
        val rest =
            scanlators
                .filter { name -> name !in ranked }
                .sortedWith(
                    compareByDescending<String> { name -> counts[name] ?: 0 }.thenBy { name -> name.lowercase() },
                )

        return ranked + rest
    }

    fun ranges(numbers: Collection<Double>): String {
        val sorted = numbers.sorted()

        if (sorted.isEmpty()) return ""

        val parts = mutableListOf<String>()
        var start = sorted.first()
        var previous = start

        fun close() {
            parts += if (start == previous) format(start) else "${format(start)}\u2013${format(previous)}"
        }

        for (number in sorted.drop(1)) {
            val isConsecutive = isWhole(previous) && isWhole(number) && number - previous == 1.0

            if (!isConsecutive) {
                close()
                start = number
            }

            previous = number
        }

        close()

        return parts.joinToString(", ")
    }

    internal fun recognizedNumber(chapter: Chapter): Double? = chapter.chapterNumber?.takeIf { number -> number >= 0.0 }

    private fun isWhole(number: Double): Boolean = number % 1.0 == 0.0

    private fun format(number: Double): String = if (isWhole(number)) number.toLong().toString() else number.toString()
}
