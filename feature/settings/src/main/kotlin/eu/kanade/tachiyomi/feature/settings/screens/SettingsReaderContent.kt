package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.onlyBottom
import eu.kanade.tachiyomi.core.ui.components.withoutBottom
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderSet
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderState
import eu.kanade.tachiyomi.feature.settings.state.SettingsReaderToggle
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.value
import eu.kanade.tachiyomi.feature.settings.state.values

// J2K's SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE, the only scale type landscape zoom applies to.
private const val SCALE_TYPE_FIT_SCREEN = 1

/**
 * J2K's Settings > Reader, one page whose button group switches between the manga and the novel reader. The manga rows
 * set the defaults that an entry without its own reading mode, orientation or viewer settings starts with; the reader
 * sheet writes the same keys. [initialTab] is the reader the page opens on: by default the one holding the row a search
 * opened.
 */
@Suppress("LongParameterList") // The page's two optional entry points: a search hit and a starting tab.
@Composable
fun SettingsReaderContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
    initialTab: SettingsReaderTab = SettingsReaderTab.holding(highlightKey),
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)
    val reader = state.reader
    var tab by rememberSaveable { mutableStateOf(initialTab) }

    SettingsScaffold(
        titleRes = R.string.settings_reading,
        onBack = onBack,
        modifier = modifier,
        isBarTinted = false,
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding.withoutBottom()),
        ) {
            TachiChoiceButtons(
                options = SettingsReaderTab.entries.map { entry -> stringResource(entry.titleRes) },
                selected = tab.ordinal,
                onSelect = { index -> tab = SettingsReaderTab.entries[index] },
            )

            // Each reader keeps its own scroll position, as J2K's pager does.
            when (tab) {
                SettingsReaderTab.MANGA -> {
                    TachiCardGroups(
                        modifier =
                            Modifier
                                .weight(1f)
                                .verticalScroll(rememberScrollState())
                                .padding(padding.onlyBottom()),
                    ) {
                        ModeAndButtonsSection(reader = reader, onEvent = onEvent, marks = marks)
                        DisplaySection(reader = reader, onEvent = onEvent, marks = marks)
                        EInkSection(reader = reader, onEvent = onEvent, marks = marks)
                        AutoScrollSection(reader = reader, onEvent = onEvent, marks = marks)
                        ReadingSection(reader = reader, onEvent = onEvent, marks = marks)
                        PagedSection(reader = reader, onEvent = onEvent, marks = marks)
                        LongStripSection(reader = reader, onEvent = onEvent, marks = marks)
                        NavigationSection(reader = reader, onEvent = onEvent, marks = marks)
                    }
                }

                SettingsReaderTab.NOVEL -> {
                    SettingsNovelReaderPage(
                        novel = state.novel,
                        onEvent = onEvent,
                        marks = marks,
                        padding = padding.onlyBottom(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun ModeAndButtonsSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.reader_mode_and_buttons)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.READING_MODE,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.DOUBLE_TAP_SPEED,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(toggle = SettingsReaderToggle.PAGE_TRANSITIONS, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSetRow(
        set = SettingsReaderSet.BOTTOM_BUTTONS,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    SettingsInfoText(textRes = R.string.certain_buttons_can_be_found)
}

@Composable
private fun DisplaySection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.display)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.ORIENTATION,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.BACKGROUND,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(toggle = SettingsReaderToggle.FULLSCREEN, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSwitchRow(toggle = SettingsReaderToggle.KEEP_SCREEN_ON, reader = reader, onEvent = onEvent, marks = marks)

    if (reader.isHdrAvailable) {
        ReaderSwitchRow(toggle = SettingsReaderToggle.HDR, reader = reader, onEvent = onEvent, marks = marks)
    }

    if (reader.isLutAvailable) {
        ReaderLutRow(reader = reader, onEvent = onEvent, marks = marks)
    }

    ReaderSwitchRow(toggle = SettingsReaderToggle.SHOW_PAGE_NUMBER, reader = reader, onEvent = onEvent, marks = marks)

    if (hasDisplayCutout()) {
        ReaderChoiceRow(
            choice = SettingsReaderChoice.LANDSCAPE_CUTOUT,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }
}

@Composable
private fun EInkSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.e_ink)
    ReaderSwitchRow(toggle = SettingsReaderToggle.FLASH, reader = reader, onEvent = onEvent, marks = marks)

    if (reader.isOn(SettingsReaderToggle.FLASH)) {
        ReaderChoiceRow(
            choice = SettingsReaderChoice.FLASH_DURATION,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
        ReaderChoiceRow(
            choice = SettingsReaderChoice.FLASH_INTERVAL,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
        ReaderChoiceRow(
            choice = SettingsReaderChoice.FLASH_COLOR,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }
}

@Composable
private fun AutoScrollSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.auto_scroll)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.AUTO_SCROLL_SPEED,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.AUTO_FLIP_INTERVAL,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.AUTOMATION_DURATION,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
}

@Composable
private fun ReadingSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.reading)
    ReaderSwitchRow(toggle = SettingsReaderToggle.SKIP_READ, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSwitchRow(toggle = SettingsReaderToggle.SKIP_FILTERED, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSwitchRow(toggle = SettingsReaderToggle.SKIP_DUPE, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSwitchRow(
        toggle = SettingsReaderToggle.ALWAYS_SHOW_CHAPTER_TRANSITION,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
}

@Composable
private fun PagedSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.paged)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.PAGER_TAP_ZONES,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.PAGER_INVERT_TAPS,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.SCALE_TYPE,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )

    if (hasDisplayCutout()) {
        ReaderChoiceRow(
            choice = SettingsReaderChoice.PAGER_CUTOUT,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }

    if (reader.value(SettingsReaderChoice.SCALE_TYPE) == SCALE_TYPE_FIT_SCREEN) {
        ReaderSwitchRow(toggle = SettingsReaderToggle.LANDSCAPE_ZOOM, reader = reader, onEvent = onEvent, marks = marks)
    }

    ReaderChoiceRow(
        choice = SettingsReaderChoice.ZOOM_START,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(toggle = SettingsReaderToggle.PAGER_CROP_BORDERS, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSwitchRow(toggle = SettingsReaderToggle.NAVIGATE_TO_PAN, reader = reader, onEvent = onEvent, marks = marks)
    PageLayoutRows(reader = reader, onEvent = onEvent, marks = marks)
}

@Composable
private fun LongStripSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.long_strip)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.WEBTOON_TAP_ZONES,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.WEBTOON_INVERT_TAPS,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.HIDE_THRESHOLD,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(
        toggle = SettingsReaderToggle.WEBTOON_CROP_BORDERS,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.SIDE_PADDING,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.WEBTOON_PAGE_LAYOUT,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(
        toggle = SettingsReaderToggle.WEBTOON_INVERT_DOUBLE_PAGES,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(toggle = SettingsReaderToggle.ZOOM_OUT, reader = reader, onEvent = onEvent, marks = marks)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.PAGE_GAP,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderSwitchRow(toggle = SettingsReaderToggle.DISABLE_ZOOM, reader = reader, onEvent = onEvent, marks = marks)
}

@Composable
private fun NavigationSection(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.navigation)
    ReaderSwitchRow(toggle = SettingsReaderToggle.VOLUME_KEYS, reader = reader, onEvent = onEvent, marks = marks)

    if (reader.isOn(SettingsReaderToggle.VOLUME_KEYS)) {
        ReaderSwitchRow(
            toggle = SettingsReaderToggle.INVERT_VOLUME_KEYS,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }

    VerticalSeekbarRows(reader = reader, onEvent = onEvent, marks = marks)

    SettingsCategory(titleRes = R.string.downloading)
    ReaderChoiceRow(
        choice = SettingsReaderChoice.PRELOAD,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    SettingsCategory(titleRes = R.string.actions)
    ReaderSwitchRow(toggle = SettingsReaderToggle.LONG_TAP, reader = reader, onEvent = onEvent, marks = marks)
    ReaderSwitchRow(
        toggle = SettingsReaderToggle.SAVE_PAGES_SEPARATELY,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
}

// The height and side rows show once a reading mode uses the vertical bar, as in J2K.
@Composable
private fun VerticalSeekbarRows(
    reader: SettingsReaderState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    ReaderSetRow(
        set = SettingsReaderSet.VERTICAL_SEEKBAR_MODES,
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )

    if (reader.values(SettingsReaderSet.VERTICAL_SEEKBAR_MODES).isNotEmpty()) {
        ReaderChoiceRow(
            choice = SettingsReaderChoice.VERTICAL_SEEKBAR_HEIGHT,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
        ReaderChoiceRow(
            choice = SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE,
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
    }
}

@Preview
@Composable
private fun SettingsReaderPreview() {
    TachiTheme(dynamicColor = false) {
        SettingsReaderContent(
            state =
                SettingsUiState(
                    reader =
                        SettingsReaderState(
                            toggles =
                                SettingsReaderToggle.entries.associateWith { it.isOnByDefault } +
                                    (SettingsReaderToggle.FLASH to true),
                        ),
                    modifiedKeys = setOf(SettingsReaderToggle.FLASH.item.key),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
