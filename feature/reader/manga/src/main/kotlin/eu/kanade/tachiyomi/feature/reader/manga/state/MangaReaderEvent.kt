package eu.kanade.tachiyomi.feature.reader.manga.state

import androidx.compose.ui.graphics.ImageBitmap
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut

sealed interface MangaReaderEvent {
    data object Loading : MangaReaderEvent

    data class SettingsLoaded(
        val settings: MangaReaderSettings,
        val viewerFlags: Int,
    ) : MangaReaderEvent

    data class ChapterLoaded(
        val title: String,
        val chapterTitle: String,
        val pages: List<String>,
        val page: Int,
        val hasPreviousChapter: Boolean,
        val hasNextChapter: Boolean,
        val previousTransition: ChapterTransition? = null,
        val nextTransition: ChapterTransition? = null,
    ) : MangaReaderEvent

    /** The decoded pages kept for the shown page and its neighbors; every other page was released. */
    data class PageImagesChanged(
        val images: Map<Int, ImageBitmap>,
    ) : MangaReaderEvent

    data class LoadFailed(
        val error: ReaderError,
        /** What the source said, for an error the reader has no words of its own for. */
        val detail: String? = null,
        /** The names to show over the message, when they are known. */
        val title: String? = null,
        val chapterTitle: String? = null,
        /** The chapters around the one that failed, which the reader can still leave for. */
        val hasPreviousChapter: Boolean = false,
        val hasNextChapter: Boolean = false,
    ) : MangaReaderEvent

    /** One page failed in a chapter whose other pages can be read. */
    data class PageFailed(
        val page: Int,
        val error: ReaderError,
    ) : MangaReaderEvent

    data class PageRetryRequested(
        val page: Int,
    ) : MangaReaderEvent

    /** The viewer settled on the page at [index], on its [side] half when a wide page is split in two. */
    data class PageShown(
        val index: Int,
        val side: PageSide? = null,
    ) : MangaReaderViewerEvent

    data class TransitionShown(
        val side: TransitionSide,
    ) : MangaReaderViewerEvent

    /** The pages a long strip shows on screen, first and last included. */
    data class VisiblePagesChanged(
        val first: Int,
        val last: Int,
    ) : MangaReaderEvent

    data class PagePrefetchRequested(
        val index: Int,
    ) : MangaReaderEvent

    /** A tap at [x] and [y], fractions of the reader's width and height. */
    data class Tapped(
        val x: Float,
        val y: Float,
    ) : MangaReaderEvent

    data class ActionRequested(
        val action: ReaderAction,
    ) : MangaReaderViewerEvent

    /** The page slider moved to [page]. */
    data class PageSelected(
        val page: Int,
    ) : MangaReaderViewerEvent

    /** A long strip scrolled by [delta] pixels while the menu was shown. */
    data class Scrolled(
        val delta: Float,
    ) : MangaReaderViewerEvent

    data class MenuVisibilityChanged(
        val isVisible: Boolean,
    ) : MangaReaderViewerEvent

    data class SettingsSheetVisibilityChanged(
        val isVisible: Boolean,
    ) : MangaReaderViewerEvent

    /** Null returns the work to the default reading mode. */
    data class ReadingModeSelected(
        val mode: ReadingMode?,
    ) : MangaReaderViewerEvent

    /** Null returns the work to the default orientation. */
    data class OrientationSelected(
        val orientation: ReaderOrientation?,
    ) : MangaReaderViewerEvent

    data object PauseRequested : MangaReaderEvent

    /** A tap on the toolbar's title; the app opens the work's details. */
    data object EntryClicked : MangaReaderEvent

    /** The settings sheet's way to every reader setting, which the app opens. */
    data object ReaderSettingsClicked : MangaReaderEvent

    /** A finger on the pages hides the tap zones J2K shows over them. */
    data object TapZonesDismissed : MangaReaderEvent

    /** A paged image setting changed in the reader sheet. */
    data class ImageSettingChanged(
        val change: ImageSettingChange,
    ) : MangaReaderEvent

    /** A setting about what surrounds the page changed in the reader sheet. */
    data class DisplaySettingChanged(
        val change: DisplaySettingChange,
    ) : MangaReaderEvent

    /** A brightness or colour setting changed in the reader sheet's filter section. */
    data class ColorSettingChanged(
        val change: ColorSettingChange,
    ) : MangaReaderEvent

    /** A document picked in the system file picker, to import as the colour LUT. */
    data class LutFileChosen(
        val uri: String,
    ) : MangaReaderLutEvent

    /** The saved colour LUT was read, or a chosen one was imported. */
    data class LutLoaded(
        val lut: ReaderLut,
    ) : MangaReaderLutEvent

    /** The chosen file is not a usable LUT; the previous LUT stays. */
    data class LutImportFailed(
        val problem: CubeLutProblem,
    ) : MangaReaderLutEvent

    /** Automatic page layout shows double pages only while the reader is wider than tall. */
    data class LandscapeChanged(
        val isLandscape: Boolean,
    ) : MangaReaderEvent

    /** An automation or page change flash setting changed in the reader sheet. */
    data class AutomationSettingChanged(
        val change: AutomationSettingChange,
    ) : MangaReaderAutomationEvent

    /** The bottom bar's auto-scroll button: starts hands-free reading, or stops it while it runs. */
    data object AutomationToggled : MangaReaderAutomationEvent

    /** A touch, a key, a pause, the end of the reader or the configured duration stops hands-free reading. */
    data object AutomationStopped : MangaReaderAutomationEvent

    /** J2K's chapter list sheet, from the bottom bar's chapters button. */
    data class ChapterListVisibilityChanged(
        val isVisible: Boolean,
    ) : MangaReaderEvent

    data class ChapterPicked(
        val path: String,
    ) : MangaReaderEvent

    data class ChapterBookmarkToggled(
        val path: String,
    ) : MangaReaderEvent

    /** A colour picked for a chapter's bookmark, which bookmarks it; 0 is the default colour. */
    data class ChapterBookmarkColored(
        val path: String,
        val color: Int,
    ) : MangaReaderEvent

    /** J2K's shift one page over in a double page layout. */
    data object DoublePageShiftToggled : MangaReaderEvent

    data object PreviousChapterRequested : MangaReaderEvent

    /** Reading back past the start, which goes on at the last page of the previous chapter, as in J2K's pager. */
    data object PreviousChapterEndRequested : MangaReaderEvent

    data object NextChapterRequested : MangaReaderEvent

    /** The Retry button of the full-screen error: loads the chapter again, or reopens the entry when that failed. */
    data object RetryRequested : MangaReaderRetryEvent

    /** The menu's reload: loads the open chapter again, at the page it is on. */
    data object ReloadRequested : MangaReaderEvent

    /** The error's Open in WebView button: the failed load runs again once when the reader is shown again. */
    data object WebViewOpened : MangaReaderRetryEvent

    /** The reader is shown again, as when the user comes back from the WebView. */
    data object Resumed : MangaReaderRetryEvent

    /** A long press on a page, while the menu shows or `reader_long_tap` is on, opens the page actions. */
    data class PageLongPressed(
        val pages: LongPressedPages,
    ) : MangaReaderPageEvent

    data class PageActionChosen(
        val action: PageAction,
    ) : MangaReaderPageEvent

    data object PageActionsDismissed : MangaReaderPageEvent

    /** The user answered yes to using the page as the cover. */
    data object CoverConfirmed : MangaReaderPageEvent

    data object CoverPromptDismissed : MangaReaderPageEvent

    data class PageActionFinished(
        val message: PageActionMessage,
    ) : MangaReaderPageEvent

    data object PageActionMessageShown : MangaReaderPageEvent

    data class PageShareReady(
        val share: PageShare,
    ) : MangaReaderPageEvent

    /** The share sheet opened, or no app could take the page. */
    data object PageShareHandled : MangaReaderPageEvent
}
