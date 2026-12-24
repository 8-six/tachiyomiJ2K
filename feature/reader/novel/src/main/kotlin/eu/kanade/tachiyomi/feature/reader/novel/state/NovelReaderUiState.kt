package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError

/**
 * The reader screen. [chapters] is the loaded window in reading order: only the current chapter in the chapter and
 * paged modes, the current one and its neighbours in the continuous mode. [offset] is the first visible character of
 * the current chapter.
 */
@Immutable
data class NovelReaderUiState(
    val isLoading: Boolean = true,
    val title: String = "",
    val chapters: List<NovelChapterText> = emptyList(),
    val currentChapterPath: String = "",
    val offset: Long = 0L,
    val jump: NovelJump? = null,
    val hasPreviousChapter: Boolean = false,
    val hasNextChapter: Boolean = false,
    val isAppending: Boolean = false,
    val appendError: ReaderError? = null,
    val error: ReaderError? = null,
    val settings: NovelReaderSettings = NovelReaderSettings(),
    val isMenuVisible: Boolean = false,
    val isSettingsSheetVisible: Boolean = false,
    val tools: NovelTextToolsState = NovelTextToolsState(),
    val isAutoScrolling: Boolean = false,
    val pageTurn: NovelPageTurn? = null,
    val fonts: NovelFontsState = NovelFontsState(),
    /** The work's bookmarked chapters, for J2K's toolbar bookmark. */
    val bookmarkedPaths: Set<String> = emptySet(),
) {
    val currentChapter: NovelChapterText?
        get() = chapters.firstOrNull { chapter -> chapter.path == currentChapterPath }

    val chapterTitle: String
        get() = currentChapter?.title.orEmpty()

    val text: String
        get() = currentChapter?.text.orEmpty()

    val progressPercent: Int
        get() = NovelProgress.percent(offset = offset, length = text.length)

    val isReady: Boolean
        get() = !isLoading && error == null
}

/**
 * What the text and its tools draw from. The scrolled text shows its own place, so there the offset is left out: it
 * changes with every line, and only the bars read it. The pager turns to it, so paged mode keeps it.
 */
internal fun NovelReaderUiState.forText(): NovelReaderUiState =
    if (settings.readingMode == NovelReadingMode.PAGED) this else copy(offset = 0L)

fun NovelReaderUiState.reduce(event: NovelReaderEvent): NovelReaderUiState =
    reduced(event).withContentsHeadings(before = this)

private fun NovelReaderUiState.reduced(event: NovelReaderEvent): NovelReaderUiState =
    when (event) {
        NovelReaderEvent.Loading -> {
            loading()
        }

        is NovelReaderEvent.SettingsLoaded -> {
            copy(settings = event.settings)
        }

        is NovelReaderEvent.ChapterLoaded -> {
            loaded(event)
        }

        is NovelReaderEvent.LoadFailed -> {
            copy(
                isLoading = false,
                error = event.error,
                chapters = emptyList(),
                hasPreviousChapter = event.hasPreviousChapter,
                hasNextChapter = event.hasNextChapter,
            )
        }

        is NovelReaderWindowEvent -> {
            reduceWindow(event)
        }

        is NovelReaderDisplayEvent -> {
            reduceDisplay(event)
        }

        is NovelReaderToolEvent -> {
            reduceTools(event)
        }

        is NovelFontEvent -> {
            reduceFont(event)
        }

        NovelReaderEvent.EndReached,
        NovelReaderEvent.StartReached,
        NovelReaderEvent.ContentFitsViewport,
        NovelReaderEvent.PauseRequested,
        -> {
            // Leaving the reader stops hands-free reading, as J2K does.
            copy(isAutoScrolling = false)
        }

        NovelReaderEvent.PreviousChapterRequested,
        NovelReaderEvent.NextChapterRequested,
        NovelReaderEvent.RetryRequested,
        NovelReaderEvent.ReloadRequested,
        NovelReaderEvent.EntryClicked,
        NovelReaderEvent.ReaderSettingsClicked,
        NovelReaderEvent.BookmarkToggled,
        is NovelReaderWebViewEvent,
        -> {
            this
        }
    }

private fun NovelReaderUiState.loading(): NovelReaderUiState =
    copy(
        isLoading = true,
        error = null,
        chapters = emptyList(),
        offset = 0L,
        hasPreviousChapter = false,
        hasNextChapter = false,
        isAppending = false,
        appendError = null,
    )

private fun NovelReaderUiState.loaded(event: NovelReaderEvent.ChapterLoaded): NovelReaderUiState =
    copy(
        isLoading = false,
        error = null,
        title = event.title,
        chapters = listOf(event.chapter),
        currentChapterPath = event.chapter.path,
        offset = event.initialOffset,
        jump = jumpTo(chapterPath = event.chapter.path, offset = event.initialOffset),
        hasPreviousChapter = event.hasPreviousChapter,
        hasNextChapter = event.hasNextChapter,
    ).withSearchRefreshed()

private fun NovelReaderUiState.reduceWindow(event: NovelReaderWindowEvent): NovelReaderUiState =
    when (event) {
        is NovelReaderEvent.AppendStarted -> {
            copy(isAppending = true, appendError = null)
        }

        is NovelReaderEvent.ChapterAppended -> {
            val window = if (chapters.any { it.path == event.chapter.path }) chapters else chapters + event.chapter

            copy(chapters = NovelChapterWindow.trimmed(window, currentChapterPath), isAppending = false)
        }

        is NovelReaderEvent.AppendFailed -> {
            copy(isAppending = false, appendError = event.error)
        }

        is NovelReaderEvent.AppendRetried -> {
            copy(appendError = null)
        }

        is NovelReaderEvent.ChapterPrepended -> {
            val window =
                if (chapters.any { it.path == event.chapter.path }) chapters else listOf(event.chapter) + chapters

            copy(chapters = NovelChapterWindow.trimmed(window, currentChapterPath))
        }

        is NovelReaderEvent.CurrentChapterChanged -> {
            copy(
                currentChapterPath = event.chapterPath,
                offset = event.offset,
                hasPreviousChapter = event.hasPreviousChapter,
                hasNextChapter = event.hasNextChapter,
                chapters = NovelChapterWindow.trimmed(chapters, event.chapterPath),
            )
        }

        is NovelReaderEvent.OffsetShown -> {
            val path = event.chapterPath

            if (path == null || path == currentChapterPath) copy(offset = event.offset) else this
        }

        is NovelReaderEvent.ProgressSelected -> {
            val chapter = currentChapter

            if (chapter == null) {
                this
            } else {
                val offset = NovelProgress.offsetOf(fraction = event.fraction, length = chapter.text.length)

                copy(offset = offset, jump = jumpTo(chapterPath = chapter.path, offset = offset))
            }
        }
    }

private fun NovelReaderUiState.reduceDisplay(event: NovelReaderDisplayEvent): NovelReaderUiState =
    when (event) {
        is NovelReaderEvent.MenuToggled -> {
            copy(isMenuVisible = !isMenuVisible)
        }

        is NovelReaderEvent.SettingsSheetVisibilityChanged -> {
            copy(isSettingsSheetVisible = event.isVisible)
        }

        is NovelReaderEvent.SettingsChanged -> {
            // The reading mode changes only through ReadingModeSelected, which also reshapes the window.
            val changed =
                event.settings.copy(
                    defaultReadingMode = settings.defaultReadingMode,
                    seriesReadingMode = settings.seriesReadingMode,
                )

            copy(settings = changed, jump = repositioned())
        }

        NovelReaderEvent.AutoScrollToggled -> {
            // Starting hides the menu so the text is in view, as the manga reader does.
            val isStarting = !isAutoScrolling && isReady

            copy(isAutoScrolling = isStarting, isMenuVisible = isMenuVisible && !isStarting)
        }

        NovelReaderEvent.AutoScrollStopped -> {
            copy(isAutoScrolling = false)
        }

        is NovelReaderEvent.PageTurnRequested -> {
            copy(
                isAutoScrolling = false,
                pageTurn = NovelPageTurn(isForward = event.isForward, id = (pageTurn?.id ?: 0L) + 1),
            )
        }

        is NovelReaderEvent.ReadingModeSelected -> {
            val changed = settings.copy(seriesReadingMode = event.mode)
            val isContinuous = changed.readingMode == NovelReadingMode.CONTINUOUS

            copy(
                settings = changed,
                isAutoScrolling = false,
                chapters = if (isContinuous) chapters else chapters.filter { it.path == currentChapterPath },
                isAppending = isAppending && isContinuous,
                appendError = appendError.takeIf { isContinuous },
                jump = repositioned(),
            )
        }
    }

internal fun NovelReaderUiState.repositioned(): NovelJump? =
    if (currentChapter == null) jump else jumpTo(chapterPath = currentChapterPath, offset = offset)

internal fun NovelReaderUiState.jumpTo(
    chapterPath: String,
    offset: Long,
): NovelJump = NovelJump(chapterPath = chapterPath, offset = offset, id = (jump?.id ?: 0L) + 1)
