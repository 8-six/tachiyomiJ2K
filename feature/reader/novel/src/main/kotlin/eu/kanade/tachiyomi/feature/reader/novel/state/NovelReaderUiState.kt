package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.reader.shared.ChapterTransition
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
    val errorDetail: String? = null,
    /** The chapter that could not be opened, whose name stands over the message. */
    val failedChapterTitle: String = "",
    val settings: NovelReaderSettings = NovelReaderSettings(),
    val isMenuVisible: Boolean = false,
    val isSettingsSheetVisible: Boolean = false,
    val tools: NovelTextToolsState = NovelTextToolsState(),
    val isAutoScrolling: Boolean = false,
    val pageTurn: NovelPageTurn? = null,
    val fonts: NovelFontsState = NovelFontsState(),
    /** Where the paged mode is in the chapter; null in the other modes. */
    val page: NovelPagePosition? = null,
    /** What the reader shows after the current chapter. */
    val nextTransition: ChapterTransition? = null,
) {
    val currentChapter: NovelChapterText?
        get() = chapters.firstOrNull { chapter -> chapter.path == currentChapterPath }

    val chapterTitle: String
        get() = currentChapter?.title ?: failedChapterTitle

    val text: String
        get() = currentChapter?.text.orEmpty()

    val progressPercent: Int
        get() = NovelProgress.percent(offset = offset, length = text.length)

    val isReady: Boolean
        get() = !isLoading && error == null

    /** The toolbars also stand over an error, with the ways out of it. */
    val isChromeVisible: Boolean
        get() = isMenuVisible || error != null

    /** The system bars come with the toolbars and with the search, whose bar runs under the status bar. */
    val isSystemBarShown: Boolean
        get() = isChromeVisible || tools.search.isOpen

    /** Whether the open chapter is bookmarked, for the toolbar's menu. */
    val isChapterBookmarked: Boolean
        get() = tools.contents.any { entry -> entry.chapterPath == currentChapterPath && entry.isBookmarked }

    /** The transition under the scrolled text. The continuous mode has it only after the last chapter. */
    val scrollEnd: ChapterTransition?
        get() =
            nextTransition?.takeIf {
                val isLast = !hasNextChapter && chapters.lastOrNull()?.path == currentChapterPath

                settings.readingMode != NovelReadingMode.CONTINUOUS || isLast
            }

    /** J2K's transition page after the last one, unless a swipe can go straight on to the next chapter. */
    val pagedEnd: ChapterTransition?
        get() =
            nextTransition?.takeIf { transition ->
                !hasNextChapter || settings.isTransitionAlwaysShown || transition.missingChapters > 0
            }
}

/**
 * What the text and its tools draw from. The scrolled text shows its own place, so there the offset is left out: it
 * changes with every line, and only the bars read it. The pager turns to it, so paged mode keeps it and leaves out the
 * page, which only the bars read too.
 */
internal fun NovelReaderUiState.forText(): NovelReaderUiState =
    if (settings.readingMode == NovelReadingMode.PAGED) copy(page = null) else copy(offset = 0L)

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
            failed(event)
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

        NovelReaderEvent.PauseRequested -> {
            // Leaving the reader stops hands-free reading, as J2K does.
            copy(isAutoScrolling = false)
        }

        NovelReaderEvent.EndReached,
        NovelReaderEvent.StartReached,
        NovelReaderEvent.ContentFitsViewport,
        NovelReaderEvent.PreviousChapterRequested,
        NovelReaderEvent.PreviousChapterEndRequested,
        NovelReaderEvent.NextChapterRequested,
        NovelReaderEvent.RetryRequested,
        NovelReaderEvent.ReloadRequested,
        NovelReaderEvent.EntryClicked,
        NovelReaderEvent.ReaderSettingsClicked,
        is NovelReaderEvent.BookmarkToggled,
        is NovelReaderWebViewEvent,
        -> {
            this
        }
    }

private fun NovelReaderUiState.failed(event: NovelReaderEvent.LoadFailed): NovelReaderUiState =
    copy(
        isLoading = false,
        error = event.error,
        errorDetail = event.detail,
        title = event.title ?: title,
        failedChapterTitle = event.chapterTitle.orEmpty(),
        currentChapterPath = event.chapterPath ?: currentChapterPath,
        chapters = emptyList(),
        hasPreviousChapter = event.hasPreviousChapter,
        hasNextChapter = event.hasNextChapter,
        isAutoScrolling = false,
    )

private fun NovelReaderUiState.loading(): NovelReaderUiState =
    copy(
        isLoading = true,
        error = null,
        failedChapterTitle = "",
        chapters = emptyList(),
        offset = 0L,
        hasPreviousChapter = false,
        hasNextChapter = false,
        isAppending = false,
        appendError = null,
        page = null,
        nextTransition = null,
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
        nextTransition = event.nextTransition,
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
                nextTransition = event.nextTransition,
                chapters = NovelChapterWindow.trimmed(chapters, event.chapterPath),
            )
        }

        is NovelReaderEvent.OffsetShown -> {
            val path = event.chapterPath

            if (path == null || path == currentChapterPath) copy(offset = event.offset) else this
        }

        is NovelReaderEvent.PageShown -> {
            copy(page = NovelPagePosition(index = event.index, count = event.count))
        }

        is NovelReaderEvent.ProgressSelected -> {
            jumpedTo(event.fraction)
        }
    }

private fun NovelReaderUiState.jumpedTo(fraction: Float): NovelReaderUiState {
    val chapter = currentChapter ?: return this
    val offset = NovelProgress.offsetOf(fraction = fraction, length = chapter.text.length)

    return copy(offset = offset, jump = jumpTo(chapterPath = chapter.path, offset = offset))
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
                // The same mode again opens no new viewer, which would count the pages anew.
                page = page.takeIf { changed.readingMode == settings.readingMode },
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
