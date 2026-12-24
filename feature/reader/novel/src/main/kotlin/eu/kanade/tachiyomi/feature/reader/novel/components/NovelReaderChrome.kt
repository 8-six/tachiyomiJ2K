package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderToolEvent
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderUiState
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReadingMode
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelToolSheet

const val NOVEL_READER_SLIDER_TAG = "novel_reader_slider"
const val NOVEL_READER_AUTO_SCROLL_TAG = "novel_reader_auto_scroll"

private val PercentWidth = 48.dp

/** J2K's reader toolbar: back, the work's title and the open chapter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NovelReaderTopBar(
    state: NovelReaderUiState,
    onBack: () -> Unit,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        TopAppBar(
            title = {
                // As in J2K, the title opens the work's details.
                val label = stringResource(R.string.novel_reader_open_entry)
                val open =
                    Modifier.clickable(onClickLabel = label, role = Role.Button) {
                        onEvent(NovelReaderEvent.EntryClicked)
                    }

                Column(
                    modifier = open.heightIn(min = TachiTokens.TouchTarget),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = state.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = state.chapterTitle,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
            navigationIcon = {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.novel_reader_back),
                    onClick = onBack,
                )
            },
            actions = {
                TextToolShortcuts(onEvent = onEvent)
                NovelReaderOverflow(state = state, onEvent = onEvent, onOpenInWebView = onOpenInWebView)
            },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }
}

/** J2K's bottom chrome: chapter buttons around the chapter progress, then the reading mode and settings. */
@Composable
internal fun NovelReaderBottomBar(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            ProgressRow(state = state, onEvent = onEvent)
            ShortcutRow(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun ProgressRow(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChapterButton(
            painter = painterResource(R.drawable.ic_novel_skip_previous_24dp),
            description = stringResource(R.string.novel_reader_previous_chapter),
            isEnabled = state.isReady && state.hasPreviousChapter,
            onClick = { onEvent(NovelReaderEvent.PreviousChapterRequested) },
        )
        Surface(
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = spacing.medium),
                horizontalArrangement = Arrangement.spacedBy(spacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = stringResource(R.string.novel_reader_percent, state.progressPercent),
                    modifier = Modifier.widthIn(min = PercentWidth),
                    style = MaterialTheme.typography.labelLarge,
                    textAlign = TextAlign.Center,
                )
                ProgressSlider(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
            }
        }

        ChapterButton(
            painter = painterResource(R.drawable.ic_novel_skip_next_24dp),
            description = stringResource(R.string.novel_reader_next_chapter),
            isEnabled = state.isReady && state.hasNextChapter,
            onClick = { onEvent(NovelReaderEvent.NextChapterRequested) },
        )
    }
}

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
    Slider(
        state = slider,
        onValueChange = { value ->
            slider.value = value
            currentOnEvent(NovelReaderEvent.ProgressSelected(value))
        },
        modifier =
            modifier
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .testTag(NOVEL_READER_SLIDER_TAG)
                .semantics { contentDescription = description },
        enabled = state.isReady && length > 0,
    )
}

@Composable
private fun ChapterButton(
    painter: Painter,
    description: String,
    isEnabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTooltip(label = description, modifier = modifier) {
        FilledTonalIconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
            enabled = isEnabled,
        ) {
            Icon(painter = painter, contentDescription = description)
        }
    }
}

@Composable
private fun ShortcutRow(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            ReadingModeShortcut(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                AutoScrollButton(state = state, onEvent = onEvent)
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                TachiIconButton(
                    icon = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.novel_reader_settings),
                    onClick = { onEvent(NovelReaderEvent.SettingsSheetVisibilityChanged(isVisible = true)) },
                )
            }
        }
    }
}

// J2K's auto-scroll action: scrolls the text, or turns pages in the paged mode, until a touch or a key stops it.
@Composable
private fun AutoScrollButton(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isRunning = state.isAutoScrolling
    val label =
        stringResource(
            if (isRunning) R.string.novel_reader_auto_scroll_stop else R.string.novel_reader_auto_scroll_start,
        )

    TachiTooltip(label = label, modifier = modifier) {
        IconButton(
            onClick = { onEvent(NovelReaderEvent.AutoScrollToggled) },
            modifier = Modifier.testTag(NOVEL_READER_AUTO_SCROLL_TAG),
            enabled = isRunning || state.isReady,
        ) {
            Icon(
                painter =
                    painterResource(
                        if (isRunning) R.drawable.ic_novel_pause_24dp else R.drawable.ic_novel_play_24dp,
                    ),
                contentDescription = label,
            )
        }
    }
}

@Composable
private fun TextToolShortcuts(onEvent: (NovelReaderEvent) -> Unit) {
    TachiIconButton(
        icon = Icons.Filled.Search,
        contentDescription = stringResource(R.string.novel_reader_search),
        onClick = { onEvent(NovelReaderToolEvent.SearchVisibilityChanged(isOpen = true)) },
    )
    TachiIconButton(
        icon = Icons.AutoMirrored.Filled.List,
        contentDescription = stringResource(R.string.novel_reader_contents),
        onClick = { onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.CONTENTS)) },
    )
    TachiIconButton(
        icon = Icons.Filled.Edit,
        contentDescription = stringResource(R.string.novel_reader_highlights),
        onClick = { onEvent(NovelReaderToolEvent.SheetChanged(NovelToolSheet.HIGHLIGHTS)) },
    )
}

@Composable
private fun ReadingModeShortcut(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val series = state.settings.seriesReadingMode
    val description = stringResource(R.string.novel_reader_reading_mode)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        TachiTextButton(
            onClick = { isExpanded = true },
            modifier =
                Modifier.sizeIn(minHeight = TachiTokens.TouchTarget).semantics {
                    contentDescription = description
                },
        ) {
            Text(text = stringResource(state.settings.readingMode.labelRes()), maxLines = 1)
            Icon(imageVector = Icons.Filled.ArrowDropDown, contentDescription = null)
        }

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            (listOf(null) + NovelReadingMode.entries).forEach { mode ->
                DropdownMenuItem(
                    text = { Text(text = stringResource(mode.labelRes())) },
                    onClick = {
                        isExpanded = false
                        onEvent(NovelReaderEvent.ReadingModeSelected(mode))
                    },
                    trailingIcon = {
                        if (mode == series) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                    },
                )
            }
        }
    }
}

// J2K's toolbar menu: bookmark the chapter, go back to its start, reload it, open it in WebView.
@Composable
private fun NovelReaderOverflow(
    state: NovelReaderUiState,
    onEvent: (NovelReaderEvent) -> Unit,
    onOpenInWebView: (() -> Unit)?,
) {
    var isOpen by remember { mutableStateOf(false) }
    val isBookmarked = state.currentChapterPath in state.bookmarkedPaths
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        TachiIconButton(
            icon = Icons.Filled.MoreVert,
            contentDescription = stringResource(R.string.novel_reader_more),
            onClick = { isOpen = true },
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            DropdownMenuItem(
                text = {
                    Text(
                        stringResource(
                            if (isBookmarked) R.string.novel_reader_remove_bookmark else R.string.novel_reader_bookmark,
                        ),
                    )
                },
                enabled = state.currentChapterPath.isNotEmpty(),
                onClick = { pick { onEvent(NovelReaderEvent.BookmarkToggled) } },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.novel_reader_chapter_start)) },
                enabled = state.isReady,
                onClick = {
                    pick {
                        onEvent(NovelReaderEvent.ProgressSelected(0f))
                        onEvent(NovelReaderEvent.MenuToggled)
                    }
                },
            )
            DropdownMenuItem(
                text = { Text(stringResource(R.string.novel_reader_reload)) },
                enabled = state.isReady,
                onClick = { pick { onEvent(NovelReaderEvent.ReloadRequested) } },
            )
            onOpenInWebView?.let { open ->
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.novel_reader_webview)) },
                    onClick = { pick(open) },
                )
            }
        }
    }
}
