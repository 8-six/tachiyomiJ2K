package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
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
import androidx.compose.runtime.CompositionLocalProvider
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
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBottomButton
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.currentPageLabel
import eu.kanade.tachiyomi.feature.reader.manga.state.indexOfPage
import eu.kanade.tachiyomi.feature.reader.manga.state.sliderLayoutDirection
import eu.kanade.tachiyomi.feature.reader.manga.state.sliderStops
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import kotlin.math.roundToInt
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val MANGA_READER_SLIDER_TAG = "manga_reader_slider"
const val MANGA_READER_PAGE_NUMBER_TAG = "manga_reader_page_number"

private const val CHROME_ALPHA = 0.95f

/** J2K's reader toolbar: back, the work's title and the open chapter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MangaReaderTopBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        TopAppBar(
            title = {
                Column {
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
                    contentDescription = stringResource(R.string.manga_reader_back),
                    onClick = onBack,
                )
            },
            actions = { AutomationButton(state = state, onEvent = onEvent) },
            colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
        )
    }
}

/**
 * J2K's bottom chrome: chapter buttons around the page seekbar, which runs right to left in the right to left pager,
 * and the configured shortcuts with the settings button.
 */
@Composable
internal fun MangaReaderBottomBar(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val direction = state.sliderLayoutDirection

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Column(
            modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(spacing.small),
            verticalArrangement = Arrangement.spacedBy(spacing.small),
        ) {
            CompositionLocalProvider(LocalLayoutDirection provides direction) {
                PageSeekRow(state = state, onEvent = onEvent)
            }

            ShortcutRow(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun PageSeekRow(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val isReady = !state.isLoading && state.error == null

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ChapterButton(
            painter = painterResource(R.drawable.ic_skip_previous_24dp),
            description = stringResource(R.string.manga_reader_previous_chapter),
            isEnabled = isReady && state.hasPreviousChapter,
            onClick = { onEvent(MangaReaderEvent.PreviousChapterRequested) },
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
                Text(text = state.currentPageLabel.takeIf { state.pages.isNotEmpty() }.orEmpty())
                PageSlider(state = state, onEvent = onEvent, modifier = Modifier.weight(1f))
                Text(
                    text =
                        state.pages.size
                            .takeIf { size -> size > 0 }
                            ?.toString()
                            .orEmpty(),
                )
            }
        }

        ChapterButton(
            painter = painterResource(R.drawable.ic_skip_next_24dp),
            description = stringResource(R.string.manga_reader_next_chapter),
            isEnabled = isReady && state.hasNextChapter,
            onClick = { onEvent(MangaReaderEvent.NextChapterRequested) },
        )
    }
}

@Composable
private fun PageSlider(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val stops = state.sliderStops
    val lastIndex = stops.lastIndex
    val description = stringResource(R.string.manga_reader_page_slider)
    val currentOnEvent by rememberUpdatedState(onEvent)
    val currentStops by rememberUpdatedState(stops)
    val stop = stops.indexOfPage(state.currentPage)
    val currentStop by rememberUpdatedState(stop)
    val slider =
        remember(lastIndex) {
            SliderState(
                stop.toFloat(),
                maxOf(a = lastIndex - 1, b = 0),
                0f..maxOf(a = lastIndex, b = 1).toFloat(),
            )
        }

    LaunchedEffect(slider) {
        snapshotFlow { currentStop }.collect { stop -> slider.value = stop.toFloat() }
    }

    // J2K turns pages while the seekbar is dragged, not only when it is let go; a spread is one stop.
    Slider(
        state = slider,
        onValueChange = { value ->
            val stop = value.roundToInt()

            slider.value = value

            if (stop !=
                currentStop
            ) {
                currentStops.getOrNull(stop)?.let { item ->
                    currentOnEvent(MangaReaderEvent.PageSelected(item.page))
                }
            }
        },
        modifier =
            modifier
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .testTag(MANGA_READER_SLIDER_TAG)
                .semantics { contentDescription = description },
        enabled = lastIndex > 0 && !state.isLoading,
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
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
        enabled = isEnabled,
    ) {
        Icon(painter = painter, contentDescription = description)
    }
}

@Composable
private fun ShortcutRow(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            state.settings.bottomButtons.forEach { button ->
                when (button) {
                    ReaderBottomButton.READING_MODE -> {
                        ReadingModeShortcut(
                            state = state,
                            onEvent = onEvent,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    ReaderBottomButton.ROTATION -> {
                        RotationShortcut(
                            state = state,
                            onEvent = onEvent,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                TachiIconButton(
                    icon = Icons.Filled.Settings,
                    contentDescription = stringResource(R.string.manga_reader_settings),
                    onClick = { onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = true)) },
                )
            }
        }
    }
}

@Composable
private fun ReadingModeShortcut(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val current = state.readingMode

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        ShortcutButton(
            painter = painterResource(current.iconRes()),
            description = stringResource(R.string.manga_reader_reading_mode),
            onClick = { isExpanded = true },
        )
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            ReadingMode.entries.forEach { mode ->
                ShortcutMenuItem(
                    label = stringResource(mode.labelRes()),
                    isSelected = mode == current,
                    onClick = {
                        isExpanded = false
                        onEvent(MangaReaderEvent.ReadingModeSelected(mode))
                    },
                )
            }
        }
    }
}

@Composable
private fun RotationShortcut(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val current = state.orientation

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        ShortcutButton(
            painter = painterResource(R.drawable.ic_screen_rotation_24dp),
            description = stringResource(SharedR.string.reader_rotation),
            onClick = { isExpanded = true },
        )
        DropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            ReaderOrientation.entries.forEach { orientation ->
                ShortcutMenuItem(
                    label = stringResource(orientation.labelRes()),
                    isSelected = orientation == current,
                    onClick = {
                        isExpanded = false
                        onEvent(MangaReaderEvent.OrientationSelected(orientation))
                    },
                )
            }
        }
    }
}

@Composable
private fun ShortcutButton(
    painter: Painter,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = onClick,
        modifier = modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
    ) {
        Icon(painter = painter, contentDescription = description)
    }
}

@Composable
private fun ShortcutMenuItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    DropdownMenuItem(
        text = { Text(text = label) },
        onClick = onClick,
        modifier = modifier,
        trailingIcon = {
            if (isSelected) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
        },
    )
}

/** J2K's page number at the bottom while the chrome is hidden. */
@Composable
internal fun PageNumberLabel(
    state: MangaReaderUiState,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(
        modifier = modifier.testTag(MANGA_READER_PAGE_NUMBER_TAG),
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = CHROME_ALPHA),
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Text(
            text = stringResource(R.string.manga_reader_page_number, state.currentPageLabel, state.pages.size),
            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.extraSmall),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
