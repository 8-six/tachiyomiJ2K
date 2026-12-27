package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.domain.WorkKey

@Immutable
data class MergedSourcesUiState(
    val rows: List<MergedSourceRow> = emptyList(),
    val isLoading: Boolean = true,
    /** The members are being asked for their chapters again after a change. */
    val isRefreshing: Boolean = false,
    /** Goes up each time the merged work was written again after a change; the page under the sheet reads it anew. */
    val refreshCount: Int = 0,
    /** The member whose removal waits for the user's confirmation. */
    val pendingRemoval: MergedSourceRow? = null,
    val isUnmergeAsked: Boolean = false,
    /** The work that took the merge's place after an unmerge; the app opens it once. */
    val restoredKey: WorkKey? = null,
) {
    // A merge keeps at least one member; unmerging is the way to end it.
    val isRemovable: Boolean get() = rows.size > 1

    /** What each member brings, by chapter number. */
    val runs: List<MergedChapterRun> get() = rows.flatMap { row -> row.runs }.sortedBy { run -> run.first }

    /** The sources' names in priority order, each once. */
    val sourceNames: String get() = rows.map { row -> row.sourceName }.distinct().joinToString()
}
