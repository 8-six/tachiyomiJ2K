package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

@Immutable
data class RecentsUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val isGrouped: Boolean = true,
    val sections: List<RecentsSection> = emptyList(),
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    /** J2K only shows the Manga/Novel chip once a novel is among the recents. */
    val hasNovels: Boolean = false,
    val query: String = "",
    val isTitleFirst: Boolean = false,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
    val isRemoveButtonShown: Boolean = true,
    val hasMore: Boolean = false,
    /** When [sections] were built; the rows say how long ago things happened from here. */
    val builtAt: Long = 0L,
    val downloads: RecentsDownloadButtons = RecentsDownloadButtons(),
    /** Shown once, then cleared with [RecentsEvent.LibraryUpdateNoticeShown]. */
    val libraryUpdateNotice: UpdatesLibraryNotice? = null,
)
