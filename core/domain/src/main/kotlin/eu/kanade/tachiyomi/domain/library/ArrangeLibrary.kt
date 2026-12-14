package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlin.random.Random

fun LibraryQuery.arrange(
    entries: List<LibraryEntry>,
    manualOrder: Map<WorkKey, Int> = emptyMap(),
    random: Random = Random.Default,
): List<LibraryGroup> {
    val filtered = filter.filtered(entries)
    val searched = search.matching(filtered)
    val sorted = sorting.sorted(searched, manualOrder, random)

    return grouping.grouped(sorted)
}
