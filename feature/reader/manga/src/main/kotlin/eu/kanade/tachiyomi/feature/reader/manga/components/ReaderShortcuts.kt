package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderUiState
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.ReaderBottomButton
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderAutoScrollShortcut
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChaptersShortcut
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderChoiceItem
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderSettingsShortcut
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderShortcutBar
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderShortcutButton
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val MANGA_READER_AUTOMATION_TAG = "manga_reader_automation"

// Auto-scroll and the settings follow the shortcuts picked in the settings.
private const val FIXED_SHORTCUTS = 2

/** The shortcuts `reader_bottom_buttons` picks that fit the reading mode, then auto-scroll and the settings button. */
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

    ReaderShortcutBar(count = buttons.size + FIXED_SHORTCUTS, modifier = modifier) { index ->
        when (index) {
            buttons.size -> {
                ReaderAutoScrollShortcut(
                    isRunning = state.isAutomationRunning,
                    isReady = state.pages.isNotEmpty(),
                    onClick = { onEvent(MangaReaderEvent.AutomationToggled) },
                    modifier = Modifier.testTag(MANGA_READER_AUTOMATION_TAG),
                )
            }

            buttons.size + 1 -> {
                ReaderSettingsShortcut(
                    onClick = { onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = true)) },
                )
            }

            else -> {
                // The WebView button is only in the list when it has somewhere to open.
                Shortcut(
                    button = buttons[index],
                    state = state,
                    onEvent = onEvent,
                    onOpenInWebView = onOpenInWebView ?: {},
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
) {
    when (button) {
        ReaderBottomButton.VIEW_CHAPTERS -> {
            ReaderChaptersShortcut(
                onClick = { onEvent(MangaReaderEvent.ChapterListVisibilityChanged(isVisible = true)) },
            )
        }

        ReaderBottomButton.WEBVIEW -> {
            ReaderShortcutButton(
                painter = painterResource(R.drawable.ic_open_in_webview_24dp),
                label = stringResource(SharedR.string.reader_open_in_webview),
                onClick = onOpenInWebView,
            )
        }

        ReaderBottomButton.READING_MODE -> {
            ReadingModeShortcut(state = state, onEvent = onEvent)
        }

        ReaderBottomButton.ROTATION -> {
            RotationShortcut(state = state, onEvent = onEvent)
        }

        ReaderBottomButton.CROP_BORDERS_PAGED, ReaderBottomButton.CROP_BORDERS_WEBTOON -> {
            CropShortcut(state = state, onEvent = onEvent)
        }

        ReaderBottomButton.SHIFT_DOUBLE_PAGE -> {
            ReaderShortcutButton(
                painter = painterResource(R.drawable.ic_page_next_outline_24dp),
                label = stringResource(R.string.manga_reader_shift_page),
                onClick = { onEvent(MangaReaderEvent.DoublePageShiftToggled) },
            )
        }

        ReaderBottomButton.PAGE_LAYOUT -> {
            PageLayoutShortcut(state = state, onEvent = onEvent)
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

    Box(modifier = modifier) {
        TachiTooltip(label = stringResource(R.string.manga_reader_crop_borders)) {
            TachiIconToggleButton(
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

    Box(modifier = modifier) {
        ReaderShortcutButton(
            painter = painterResource(icon),
            label = stringResource(R.string.manga_reader_page_layout),
            onClick = { isExpanded = true },
        )
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            PageLayout.entries.forEach { layout ->
                ReaderChoiceItem(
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

    Box(modifier = modifier) {
        ReaderShortcutButton(
            painter = painterResource(current.iconRes()),
            label = stringResource(SharedR.string.reader_reading_mode),
            onClick = { isExpanded = true },
        )
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            ReadingMode.entries.forEach { mode ->
                ReaderChoiceItem(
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

    Box(modifier = modifier) {
        ReaderShortcutButton(
            painter = painterResource(R.drawable.ic_screen_rotation_24dp),
            label = stringResource(SharedR.string.reader_rotation),
            onClick = { isExpanded = true },
        )
        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            ReaderOrientation.entries.forEach { orientation ->
                ReaderChoiceItem(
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
