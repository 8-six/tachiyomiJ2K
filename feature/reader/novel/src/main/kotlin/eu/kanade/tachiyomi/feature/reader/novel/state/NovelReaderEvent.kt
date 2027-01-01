package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError

sealed interface NovelReaderEvent {
    data object Loading : NovelReaderEvent

    /** Turns the bookmark of the chapter at [path] on or off, or sets it in [color] when one was picked. */
    data class BookmarkToggled(
        val path: String,
        val color: Int? = null,
    ) : NovelReaderEvent

    data class SettingsLoaded(
        val settings: NovelReaderSettings,
    ) : NovelReaderEvent

    /** A chapter opened on its own: the window restarts with it at [initialOffset]. */
    data class ChapterLoaded(
        val title: String,
        val chapter: NovelChapterText,
        val initialOffset: Long,
        val hasPreviousChapter: Boolean,
        val hasNextChapter: Boolean,
        val nextTransition: ChapterTransition? = null,
    ) : NovelReaderEvent

    data class LoadFailed(
        val error: ReaderError,
        /** What the source said, for an error the reader has no words of its own for. */
        val detail: String? = null,
        /** The names to show over the message, when they are known. */
        val title: String? = null,
        val chapterTitle: String? = null,
        val chapterPath: String? = null,
        /** The chapters around the one that failed, which the reader can still leave for. */
        val hasPreviousChapter: Boolean = false,
        val hasNextChapter: Boolean = false,
    ) : NovelReaderEvent

    /** The continuous reader reached the end of its window and loads the chapter after it. */
    data object AppendStarted : NovelReaderWindowEvent

    data class ChapterAppended(
        val chapter: NovelChapterText,
    ) : NovelReaderWindowEvent

    data class AppendFailed(
        val error: ReaderError,
    ) : NovelReaderWindowEvent

    data object AppendRetried : NovelReaderWindowEvent

    data class ChapterPrepended(
        val chapter: NovelChapterText,
    ) : NovelReaderWindowEvent

    /** Scrolling moved the top of the screen into another loaded chapter. */
    data class CurrentChapterChanged(
        val chapterPath: String,
        val offset: Long,
        val hasPreviousChapter: Boolean,
        val hasNextChapter: Boolean,
        val nextTransition: ChapterTransition? = null,
    ) : NovelReaderWindowEvent

    /** The first visible character; [chapterPath] is null for the current chapter. */
    data class OffsetShown(
        val offset: Long,
        val chapterPath: String? = null,
    ) : NovelReaderWindowEvent

    /** The paged mode settled on a page of [count]; [index] is [count] on the transition after the last one. */
    data class PageShown(
        val index: Int,
        val count: Int,
    ) : NovelReaderWindowEvent

    data object EndReached : NovelReaderEvent

    /** The continuous reader is back at the top of its first chapter after scrolling. */
    data object StartReached : NovelReaderEvent

    data object ContentFitsViewport : NovelReaderEvent

    data object PauseRequested : NovelReaderEvent

    data object PreviousChapterRequested : NovelReaderEvent

    /** Reading back past the start, which goes on at the end of the previous chapter, as in J2K's pager. */
    data object PreviousChapterEndRequested : NovelReaderEvent

    data object NextChapterRequested : NovelReaderEvent

    /** The Retry button of the full-screen error: loads the chapter again, or reopens the entry when that failed. */
    data object RetryRequested : NovelReaderEvent

    /** J2K's toolbar "Reload chapter": loads the open chapter again and stays where the reader was. */
    data object ReloadRequested : NovelReaderEvent

    /** J2K's tap on the toolbar title: the work's details, which the screen opens. */
    data object EntryClicked : NovelReaderEvent

    /** J2K's button on the settings sheet: the reader settings, which the screen opens. */
    data object ReaderSettingsClicked : NovelReaderEvent

    /** The error's Open in WebView button: the failed load runs again once when the reader is shown again. */
    data object WebViewOpened : NovelReaderWebViewEvent

    /** The reader is shown again, as when the user comes back from the WebView. */
    data object Resumed : NovelReaderWebViewEvent

    /** The progress slider moved to [fraction] of the current chapter. */
    data class ProgressSelected(
        val fraction: Float,
    ) : NovelReaderWindowEvent

    data object MenuToggled : NovelReaderDisplayEvent

    data class SettingsSheetVisibilityChanged(
        val isVisible: Boolean,
    ) : NovelReaderDisplayEvent

    /** A display setting changed; the reading mode goes through [ReadingModeSelected]. */
    data class SettingsChanged(
        val settings: NovelReaderSettings,
    ) : NovelReaderDisplayEvent

    /** The play button starts hands-free reading, or stops it. */
    data object AutoScrollToggled : NovelReaderDisplayEvent

    /** A touch, a key, the end of the book or leaving the reader stops hands-free reading. */
    data object AutoScrollStopped : NovelReaderDisplayEvent

    /** A volume key asks to move one screen forward or back. */
    data class PageTurnRequested(
        val isForward: Boolean,
    ) : NovelReaderDisplayEvent

    /** The series reading mode, or null to follow the default mode. */
    data class ReadingModeSelected(
        val mode: NovelReadingMode?,
    ) : NovelReaderDisplayEvent
}
