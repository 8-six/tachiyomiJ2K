package eu.kanade.tachiyomi.feature.recents.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.preferences.GroupType

@Immutable
data class HistoryUiState(
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
    val items: List<HistoryItem> = emptyList(),
    val grouping: GroupType = GroupType.ByWeek,
    val kindFilter: RecentsKindFilter = RecentsKindFilter.ALL,
    /** J2K only shows the Manga/Novel chip once the history holds a novel. */
    val hasNovels: Boolean = false,
    val query: String = "",
    val isTitleFirst: Boolean = false,
    val isUniformCovers: Boolean = true,
    val isOutlineOnCovers: Boolean = true,
    val isRemoveButtonShown: Boolean = true,
    val isCollapsedByDefault: Boolean = true,
    /** Rows the user opened or closed against [isCollapsedByDefault]. */
    val toggledKeys: Set<String> = emptySet(),
    val hasMore: Boolean = false,
    /** When [items] were built; the rows say how long ago each chapter was read from here. */
    val builtAt: Long = 0L,
    val downloads: RecentsDownloadButtons = RecentsDownloadButtons(),
    /** Shown once, then cleared with [HistoryEvent.LibraryUpdateNoticeShown]. */
    val libraryUpdateNotice: UpdatesLibraryNotice? = null,
)

/** The read chapter a row stands for, which is folded in when the row offers the next chapter. */
val HistoryItem.historyChapter: HistoryChapter
    get() = if (isNextChapter) extraChapters.first() else chapter

fun HistoryUiState.isExpanded(item: HistoryItem): Boolean {
    val isToggled = item.key in toggledKeys
    val isOpenByDefault = !isCollapsedByDefault

    return item.extraChapters.isNotEmpty() && isToggled != isOpenByDefault
}
