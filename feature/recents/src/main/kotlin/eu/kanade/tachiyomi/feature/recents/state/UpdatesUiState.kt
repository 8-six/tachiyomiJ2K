package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable

@Immutable
data class UpdatesUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val sections: List<UpdatesSection> = emptyList(),
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    /** J2K only shows the Manga/Novel chip once the list holds a novel. */
    val hasNovels: Boolean = false,
    val query: String = "",
    val isTitleFirst: Boolean = false,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
    /** J2K `show_updated_time`: off keeps rows small, with no time line. */
    val isUpdatedTimeShown: Boolean = false,
    /** J2K `sort_fetched_time`: rows of a day by fetch time instead of upload time. */
    val isSortedByFetch: Boolean = false,
    val isCollapsedByDefault: Boolean = false,
    /** Rows the user opened or closed against [isCollapsedByDefault]. */
    val toggledKeys: Set<String> = emptySet(),
    val hasMore: Boolean = false,
    /** When [sections] were built; times and day headers are worked out from here. */
    val builtAt: Long = 0L,
    /** J2K's `library_update_last_timestamp`: shown on the first day header when above zero. */
    val lastUpdatedAt: Long = 0L,
    val downloads: RecentsDownloadButtons = RecentsDownloadButtons(),
    /** Shown once, then cleared with [UpdatesEvent.LibraryUpdateNoticeShown]. */
    val libraryUpdateNotice: UpdatesLibraryNotice? = null,
)

fun UpdatesUiState.isExpanded(item: UpdatesItem): Boolean {
    val isToggled = item.key in toggledKeys
    val isOpenByDefault = !isCollapsedByDefault

    return item.extraChapters.isNotEmpty() && isToggled != isOpenByDefault
}
