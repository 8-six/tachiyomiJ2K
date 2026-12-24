package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBottomButton
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

/** The shortcuts `reader_bottom_buttons` picks that fit the reading mode, then the settings button, as J2K's bar. */
@Composable
internal fun ShortcutRow(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
    onOpenInWebView: (() -> Unit)? = null,
) {
    val buttons =
        state.settings.bottomButtons.filter { button ->
            button.isShownIn(state.readingMode) &&
                (button != ReaderBottomButton.WEBVIEW || onOpenInWebView != null) &&
                (button != ReaderBottomButton.SHIFT_DOUBLE_PAGE || state.isDoublePage)
        }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
    ) {
        Row(horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
            buttons.forEach { button ->
                Shortcut(
                    button = button,
                    state = state,
                    onEvent = onEvent,
                    // The WebView button is only in the list when it has somewhere to open.
                    onOpenInWebView = onOpenInWebView ?: {},
                    modifier = Modifier.weight(1f),
                )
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
private fun Shortcut(
    button: ReaderBottomButton,
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    onOpenInWebView: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (button) {
        ReaderBottomButton.VIEW_CHAPTERS -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                ShortcutButton(
                    painter = rememberVectorPainter(Icons.AutoMirrored.Filled.List),
                    description = stringResource(R.string.manga_reader_chapters),
                    onClick = { onEvent(MangaReaderEvent.ChapterListVisibilityChanged(isVisible = true)) },
                )
            }
        }

        ReaderBottomButton.WEBVIEW -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                ShortcutButton(
                    painter = painterResource(R.drawable.ic_open_in_webview_24dp),
                    description = stringResource(SharedR.string.reader_open_in_webview),
                    onClick = onOpenInWebView,
                )
            }
        }

        ReaderBottomButton.READING_MODE -> {
            ReadingModeShortcut(state = state, onEvent = onEvent, modifier = modifier)
        }

        ReaderBottomButton.ROTATION -> {
            RotationShortcut(state = state, onEvent = onEvent, modifier = modifier)
        }

        ReaderBottomButton.CROP_BORDERS_PAGED, ReaderBottomButton.CROP_BORDERS_WEBTOON -> {
            CropShortcut(state = state, onEvent = onEvent, modifier = modifier)
        }

        ReaderBottomButton.SHIFT_DOUBLE_PAGE -> {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                ShortcutButton(
                    painter = painterResource(R.drawable.ic_page_next_outline_24dp),
                    description = stringResource(R.string.manga_reader_shift_page),
                    onClick = { onEvent(MangaReaderEvent.DoublePageShiftToggled) },
                )
            }
        }

        ReaderBottomButton.PAGE_LAYOUT -> {
            PageLayoutShortcut(state = state, onEvent = onEvent, modifier = modifier)
        }
    }
}

// J2K's crop button turns on the preference the shown viewer crops with: the long strip with gaps uses the paged one.
@Composable
private fun CropShortcut(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = state.readingMode
    val isCropped = if (mode.isPaged) state.settings.isBorderCropped else state.isStripBorderCropped

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        TachiTooltip(label = stringResource(R.string.manga_reader_crop_borders)) {
            IconToggleButton(
                checked = isCropped,
                onCheckedChange = { isChecked ->
                    val change =
                        if (mode.isPaged || mode == ReadingMode.CONTINUOUS_VERTICAL) {
                            ImageSettingChange.BordersCropped(isChecked)
                        } else {
                            ImageSettingChange.WebtoonBordersCropped(isChecked)
                        }

                    onEvent(MangaReaderEvent.ImageSettingChanged(change))
                },
                modifier = Modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
            ) {
                Icon(
                    painter = painterResource(if (isCropped) R.drawable.ic_crop_24dp else R.drawable.ic_crop_free_24dp),
                    contentDescription = stringResource(R.string.manga_reader_crop_borders),
                )
            }
        }
    }
}

@Composable
private fun PageLayoutShortcut(
    state: MangaReaderUiState,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isExpanded by remember { mutableStateOf(false) }
    val current = state.settings.pageLayout
    // J2K's icons: two pages, one page split in two when wide pages are split, or one page.
    val icon =
        when {
            current.isDouble(isLandscape = state.isLandscape) -> R.drawable.ic_book_open_variant_24dp
            state.settings.isWidePageSplit || current == PageLayout.SPLIT_PAGES -> R.drawable.ic_book_open_split_24dp
            else -> R.drawable.ic_single_page_24dp
        }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        ShortcutButton(
            painter = painterResource(icon),
            description = stringResource(R.string.manga_reader_page_layout),
            onClick = { isExpanded = true },
        )
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            PageLayout.entries.forEach { layout ->
                ShortcutMenuItem(
                    label = stringResource(layout.labelRes()),
                    isSelected = layout == current,
                    onClick = {
                        isExpanded = false
                        onEvent(MangaReaderEvent.ImageSettingChanged(ImageSettingChange.Layout(layout)))
                    },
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
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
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
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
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
    TachiTooltip(label = description, modifier = modifier) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.sizeIn(minWidth = TachiTokens.TouchTarget, minHeight = TachiTokens.TouchTarget),
        ) {
            Icon(painter = painter, contentDescription = description)
        }
    }
}

@Composable
private fun ShortcutMenuItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        onClick = onClick,
        modifier = modifier,
        trailingIcon = {
            if (isSelected) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
        },
    )
}
