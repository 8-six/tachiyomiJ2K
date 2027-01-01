package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBottomButton
import eu.kanade.tachiyomi.feature.reader.manga.state.currentPageLabel
import eu.kanade.tachiyomi.feature.reader.manga.state.sliderLayoutDirection
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBottomBar
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderMenu
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderMenuAction
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderPositionPill
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderProgressRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderProgressState
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderTopBar
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val MANGA_READER_PAGE_NUMBER_TAG = "manga_reader_page_number"

/** J2K's reader toolbar: back, the work's title, the open chapter and the chapter's menu. */
@Composable
internal fun MangaReaderTopBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
) {
    // The bottom bar may have the same button, when it is picked in the settings.
    val isWebViewShortcutShown = ReaderBottomButton.WEBVIEW in state.settings.bottomButtons

    ReaderTopBar(
        title = state.title,
        chapterTitle = state.chapterTitle,
        onTitleClick = { onEvent(MangaReaderEvent.EntryClicked) },
        onBack = onBack,
        modifier = modifier,
        actions = {
            ReaderMenu(
                actions =
                    listOfNotNull(
                        ReaderMenuAction.BOOKMARK,
                        ReaderMenuAction.CHAPTER_START,
                        ReaderMenuAction.RELOAD,
                        ReaderMenuAction.WEBVIEW.takeIf { onOpenInWebView != null && !isWebViewShortcutShown },
                    ),
                isBookmarked = state.isChapterBookmarked,
                isReady = state.pages.isNotEmpty(),
                onPick = { action ->
                    when (action) {
                        ReaderMenuAction.BOOKMARK -> {
                            onEvent(MangaReaderEvent.ChapterBookmarkToggled(state.currentChapterPath))
                        }

                        ReaderMenuAction.CHAPTER_START -> {
                            onEvent(MangaReaderEvent.PageSelected(0))
                            onEvent(MangaReaderEvent.MenuVisibilityChanged(isVisible = false))
                        }

                        ReaderMenuAction.RELOAD -> {
                            onEvent(MangaReaderEvent.ReloadRequested)
                        }

                        ReaderMenuAction.WEBVIEW -> {
                            onOpenInWebView?.invoke()
                        }

                        ReaderMenuAction.HIGHLIGHTS -> {}
                    }
                },
            )
        },
    )
}

/**
 * J2K's bottom chrome: chapter buttons around the page seekbar, which runs right to left in the right to left pager,
 * and the configured shortcuts with the settings button. The seekbar row is left out while the vertical bar shows.
 */
@Composable
internal fun MangaReaderBottomBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    isPageSeekShown: Boolean = true,
    onOpenInWebView: (() -> Unit)? = null,
) {
    val direction = state.sliderLayoutDirection

    val progress: @Composable () -> Unit = {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            ReaderProgressRow(
                state = state.progress(),
                onOpenChapter = { side -> onEvent(side.openEvent()) },
            ) { room ->
                // A chapter that failed has no pages to move through; its room stays.
                if (state.error == null) {
                    PageSlider(state = state, onEvent = onEvent, modifier = room)
                } else {
                    Spacer(modifier = room.height(TachiTokens.TouchTarget))
                }
            }
        }
    }

    ReaderBottomBar(progress = progress.takeIf { isPageSeekShown }, modifier = modifier) {
        ShortcutRow(state = state, onEvent = onEvent, onOpenInWebView = onOpenInWebView)
    }
}

// A chapter that failed can still be left for the ones around it.
internal fun MangaReaderUiState.progress(): ReaderProgressState =
    ReaderProgressState(
        position = if (pages.isEmpty()) "" else currentPageLabel,
        total = if (pages.isEmpty()) "" else pages.size.toString(),
        hasPreviousChapter = !isLoading && hasPreviousChapter,
        hasNextChapter = !isLoading && hasNextChapter,
    )

/** The event that opens the chapter on this side. */
internal fun TransitionSide.openEvent(): MangaReaderEvent =
    if (this == TransitionSide.NEXT) {
        MangaReaderEvent.NextChapterRequested
    } else {
        MangaReaderEvent.PreviousChapterRequested
    }

/** J2K's page number at the bottom while the chrome is hidden. */
@NonRestartableComposable
@Composable
internal fun PageNumberLabel(
    state: MangaReaderUiState,
    modifier: Modifier = Modifier,
) {
    ReaderPositionPill(
        text = stringResource(SharedR.string.reader_position, state.currentPageLabel, state.pages.size.toString()),
        modifier = modifier.testTag(MANGA_READER_PAGE_NUMBER_TAG),
    )
}
