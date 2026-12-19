package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.library.SmartMergeMode

/** What J2K's scanlator sheet shows: every group the chapters name, in priority then coverage order. */
@Immutable
data class EntryScanlators(
    val order: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    val mergeMode: SmartMergeMode = SmartMergeMode.FOLLOW_GLOBAL,
)
