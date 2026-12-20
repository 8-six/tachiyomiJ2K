package eu.kanade.tachiyomi.feature.manga.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings

/** The list's sort and filters as shown, and whether each half is the work's own or the global default. */
@Immutable
data class EntryListSettings(
    val shown: ChapterListSettings = ChapterListSettings(),
    val isLocalSort: Boolean = false,
    val isLocalFilter: Boolean = false,
    val isHiddenShown: Boolean = false,
)
