package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** Chapters of a merge that follow each other and all come from the member [key]. */
data class MergedChapterRun(
    val key: WorkKey,
    val first: Double,
    val last: Double,
    val count: Int,
)

/** The chapters of each member as runs, by number. A number nobody has does not end a run. */
internal fun mergedChapterRuns(numbers: Map<WorkKey, Set<Double>>): List<MergedChapterRun> {
    val chapters = numbers.flatMap { (key, own) -> own.map { number -> number to key } }.sortedBy { it.first }
    val runs = mutableListOf<MergedChapterRun>()

    for ((number, key) in chapters) {
        val open = runs.lastOrNull()?.takeIf { run -> run.key == key }

        if (open == null) {
            runs += MergedChapterRun(key = key, first = number, last = number, count = 1)
        } else {
            runs[runs.lastIndex] = open.copy(last = number, count = open.count + 1)
        }
    }

    return runs
}
