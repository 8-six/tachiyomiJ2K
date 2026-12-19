package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

/** What picking a work in the merge search led to; the app reads each once. */
data class MergePickUiState(
    val mergedKey: WorkKey? = null,
    val isRejected: Boolean = false,
)
