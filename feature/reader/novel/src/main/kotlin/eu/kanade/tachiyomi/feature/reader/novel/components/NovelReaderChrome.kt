package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.SliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSlider
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderSettings
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet
import eu.kanade.tachiyomi.feature.reader.shared.TransitionSide
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderAutoScrollShortcut
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBottomBar
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersShortcut
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceItem
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderMenu
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderMenuAction
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderPositionPill
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderProgressRow
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderProgressState
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsShortcut
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderShortcutBar
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderShortcutButton
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderTopBar
import eu.kanade.tachiyomi.feature.reader.shared.components.progressSemantics
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val NOVEL_READER_SLIDER_TAG = "novel_reader_slider"
const val NOVEL_READER_AUTO_SCROLL_TAG = "novel_reader_auto_scroll"
const val NOVEL_READER_POSITION_TAG = "novel_reader_position"

private const val FULL_PERCENT = 100

// Chapters, the reading mode, auto-scroll and the settings, in the manga reader's order.
private const val SHORTCUTS = 4

/** J2K's reader toolbar: back, the work's title, the open chapter, the search and the chapter's menu. */
@Composable
internal fun NovelReaderTopBar(
    state: NovelReaderUiState,
    onBack: () -> Unit,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
) {
    ReaderTopBar(
        title = state.title,
        chapterTitle = state.chapterTitle,
        onTitleClick = { onEvent(NovelReaderEvent.EntryClicked) },
        onBack = onBack,
        modifier = modifier,
        actions = {
            TachiIconButton(
                icon = Icons.Filled.Search,
                contentDescription = stringResource(R.string.novel_reader_search),
                onClick = { onEvent(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = true)) },
            )
            ReaderMenu(
                actions =
                    listOfNotNull(
                        ReaderMenuAction.BOOKMARK,
                        ReaderMenuAction.HIGHLIGHTS,
                        ReaderMenuAction.CHAPTER_START,
                        ReaderMenuAction.RELOAD,
                        ReaderMenuAction.WEBVIEW.takeIf { onOpenInWebView != null },
                    ),
                isBookmarked = state.isChapterBookmarked,
                isReady = state.isReady,
                onPick = { action ->
                    when (action) {
                        ReaderMenuAction.BOOKMARK -> {
                            onEvent(NovelReaderEvent.BookmarkToggled(state.currentChapterPath))
                        }

                        ReaderMenuAction.HIGHLIGHTS -> {
                            onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.HIGHLIGHTS))
                        }

                        ReaderMenuAction.CHAPTER_START -> {
                            onEvent(NovelReaderEvent.ProgressSelected(0f))
                            onEvent(NovelReaderEvent.MenuToggled)
                        }

                        ReaderMenuAction.RELOAD -> {
                            onEvent(NovelReaderEvent.ReloadRequested)
                        }

                        ReaderMenuAction.WEBVIEW -> {
                            onOpenInWebView?.invoke()
                        }
                    }
                },
            )
        },
    )
}

/** J2K's bottom chrome: chapter buttons around the chapter progress, then the reader's shortcuts. */
@Composable
internal fun NovelReaderBottomBar(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progress = state.progress()

    val progressRow: @Composable () -> Unit = {
        ReaderProgressRow(
            state = progress,
            onOpenChapter = { side ->
                onEvent(
                    if (side == TransitionSide.NEXT) {
                        NovelReaderEvent.NextChapterRequested
                    } else {
                        NovelReaderEvent.PreviousChapterRequested
                    },
                )
            },
        ) { room -> ProgressSlider(state = state, onEvent = onEvent, modifier = room) }
    }

    ReaderBottomBar(progress = progressRow, modifier = modifier) {
        ReaderShortcutBar(count = SHORTCUTS) { index ->
            when (index) {
                0 -> {
                    ReaderChaptersShortcut(
                        onClick = { onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.CONTENTS)) },
                    )
                }

                1 -> {
                    ReadingModeShortcut(settings = state.settings, onEvent = onEvent)
                }

                2 -> {
                    ReaderAutoScrollShortcut(
                        isRunning = state.isAutoScrolling,
                        isReady = state.isReady,
                        onClick = { onEvent(NovelReaderEvent.AutoScrollToggled) },
                        modifier = Modifier.testTag(NOVEL_READER_AUTO_SCROLL_TAG),
                    )
                }

                else -> {
                    ReaderSettingsShortcut(
                        onClick = { onEvent(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = true)) },
                    )
                }
            }
        }
    }
}

/** J2K's place in the chapter while the chrome is hidden: the page, or the percent of a scrolled text. */
@Composable
internal fun NovelPositionPill(
    state: NovelReaderUiState,
    modifier: Modifier = Modifier,
) {
    val position = state.positionText()

    ReaderPositionPill(
        text =
            if (state.page == null) {
                position
            } else {
                stringResource(SharedR.string.reader_position, position, state.totalText())
            },
        modifier = modifier.testTag(NOVEL_READER_POSITION_TAG),
    )
}

@Composable
@ReadOnlyComposable
private fun NovelReaderUiState.progress(): ReaderProgressState =
    ReaderProgressState(
        position = positionText(),
        total = totalText(),
        hasPreviousChapter = !isLoading && hasPreviousChapter,
        hasNextChapter = !isLoading && hasNextChapter,
    )

// The pages count from the first layout on; until then, and in the scrolled modes, the place is a percent.
@Composable
@ReadOnlyComposable
private fun NovelReaderUiState.positionText(): String =
    page?.run { number.toString() } ?: stringResource(R.string.novel_reader_percent, progressPercent)

@Composable
@ReadOnlyComposable
private fun NovelReaderUiState.totalText(): String =
    page?.run { count.toString() } ?: stringResource(R.string.novel_reader_percent, FULL_PERCENT)

@Composable
private fun ProgressSlider(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.novel_reader_progress)
    val length = state.text.length
    val shown = if (length > 0) (state.offset.toFloat() / length).coerceIn(minimumValue = 0f, maximumValue = 1f) else 0f
    val fraction by rememberUpdatedState(shown)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val slider = remember { SliderState(shown) }

    LaunchedEffect(slider) {
        snapshotFlow { fraction }.collect { value -> slider.value = value }
    }

    // Like J2K's seekbar, the text follows the thumb while it is dragged.
    TachiSlider(
        state = slider,
        onValueChange = { value ->
            slider.value = value
            currentOnEvent(NovelReaderEvent.ProgressSelected(value))
        },
        modifier =
            modifier
                .testTag(NOVEL_READER_SLIDER_TAG)
                .progressSemantics(label = description, progress = state.progress()),
        enabled = state.isReady && length > 0,
    )
}

@Composable
private fun ReadingModeShortcut(
    settings: NovelReaderSettings,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        ReaderShortcutButton(
            painter = painterResource(settings.readingMode.iconRes()),
            label = stringResource(SharedR.string.reader_reading_mode),
            onClick = { isExpanded = true },
        )
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            (listOf(null) + NovelReadingMode.entries).forEach { mode ->
                ReaderChoiceItem(
                    label = stringResource(mode.labelRes()),
                    isSelected = mode == settings.seriesReadingMode,
                    onClick = {
                        isExpanded = false
                        onEvent(NovelReaderEvent.ReadingModeSelected(mode))
                    },
                )
            }
        }
    }
}
