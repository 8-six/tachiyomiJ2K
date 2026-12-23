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
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptionSpec
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptions
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsTabRow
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

// OrientationType's flag: its position shifted past the three reading mode bits.
private const val ORIENTATION_SHIFT = 3

// J2K's SubsamplingScaleImageView.SCALE_TYPE_CENTER_INSIDE, the only scale type landscape zoom applies to.
private const val SCALE_TYPE_FIT_SCREEN = 1

private val READING_MODES =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4, 5),
        labels =
            listOf(
                R.string.left_to_right_viewer,
                R.string.right_to_left_viewer,
                R.string.vertical_viewer,
                R.string.long_strip,
                R.string.continuous_vertical,
            ),
    )

// 0 breaks the image viewer, so J2K's "no animation" is 1 ms.
private val DOUBLE_TAP_SPEEDS =
    SettingsReaderOptionSpec(
        values = listOf(1, 250, 500),
        labels = listOf(R.string.no_animation, R.string.fast, R.string.normal),
    )

private val ORIENTATIONS =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4, 5).map { position -> position shl ORIENTATION_SHIFT },
        labels =
            listOf(
                R.string.free,
                R.string.portrait,
                R.string.landscape,
                R.string.locked_portrait,
                R.string.locked_landscape,
            ),
    )

// ReaderBackgroundColor in J2K's list order, which is not the stored order.
private val BACKGROUNDS =
    SettingsReaderOptionSpec(
        values = listOf(0, 4, 1, 2, 3),
        labels =
            listOf(
                R.string.white,
                R.string.gray_background,
                R.string.black,
                R.string.smart_based_on_page,
                R.string.smart_based_on_page_and_theme,
            ),
    )

private val LANDSCAPE_CUTOUTS = indexed(R.string.pad_cutout_areas, R.string.ignore_cutout_areas)
private val PAGER_CUTOUTS = indexed(R.string.pad_cutout_areas, R.string.start_past_cutout, R.string.ignore_cutout_areas)
private val FLASH_COLORS = indexed(R.string.flash_black, R.string.flash_white, R.string.flash_white_then_black)

// J2K's tap zone list (`reader_nav`), stored as the index.
private val TAP_ZONES =
    indexed(
        R.string.default_value,
        R.string.l_nav,
        R.string.kindlish_nav,
        R.string.edge_nav,
        R.string.right_and_left_nav,
        R.string.disabled,
    )

// TappingInvertMode, stored by name and held here as its ordinal.
private val INVERT_TAPS = indexed(R.string.none, R.string.horizontally, R.string.vertically, R.string.both_axes)

private val SCALE_TYPES =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4, 5, 6),
        labels =
            listOf(
                R.string.fit_screen,
                R.string.stretch,
                R.string.fit_width,
                R.string.fit_height,
                R.string.original_size,
                R.string.smart_fit,
            ),
    )

private val ZOOM_STARTS =
    SettingsReaderOptionSpec(
        values = listOf(1, 2, 3, 4),
        labels = listOf(R.string.automatic, R.string.left, R.string.right, R.string.center),
    )

private val HIDE_THRESHOLDS =
    indexed(R.string.pref_highest, R.string.pref_high, R.string.pref_low, R.string.pref_lowest)

// The webtoon stores PageLayout's webtoon value: 0 single page, 1 split.
private val WEBTOON_PAGE_LAYOUTS = indexed(R.string.single_page, R.string.split_double_pages)

private val FLASH_DURATIONS = 100..1500 step 100
private val FLASH_INTERVALS = 1..10
private val AUTO_SCROLL_SPEEDS = 1..20
private val AUTO_FLIP_INTERVALS = 1..30
private val AUTOMATION_DURATIONS = 0..120 step 5
private val SIDE_PADDINGS = 0..25 step 5
private val PAGE_GAPS = 0..32 step 4
private val PRELOAD_SIZES = 4..20 step 2
private val VERTICAL_SEEKBAR_HEIGHTS = 60..100 step 5

// J2K's Left and Right buttons over `reader_vertical_seekbar_dock_left`, held here as 1 and 0.
private val VERTICAL_SEEKBAR_SIDES =
    SettingsReaderOptionSpec(values = listOf(1, 0), labels = listOf(R.string.left, R.string.right))

private val TAB_TITLES = SettingsReaderTab.entries.map { tab -> tab.titleRes }

/**
 * J2K's Settings > Reader, with its Manga and Novel tabs. The manga rows set the defaults that an entry without its
 * own reading mode, orientation or viewer settings starts with; the reader sheet writes the same keys. [initialTab] is
 * the tab the page opens on: by default the one holding the row a search opened.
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
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding),
        ) {
            SettingsTabRow(
                titles = TAB_TITLES,
                selected = tab.ordinal,
                onSelect = { index -> tab = SettingsReaderTab.entries[index] },
            )

            // Each tab keeps its own scroll position, as J2K's pager does.
            when (tab) {
                SettingsReaderTab.MANGA -> {
                    TachiCardGroups(modifier = Modifier.weight(1f).verticalScroll(rememberScrollState())) {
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
        options = labeledOptions(READING_MODES),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.DOUBLE_TAP_SPEED,
        options = labeledOptions(DOUBLE_TAP_SPEEDS),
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
        options = labeledOptions(ORIENTATIONS),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.BACKGROUND,
        options = labeledOptions(BACKGROUNDS),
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
            options = labeledOptions(LANDSCAPE_CUTOUTS),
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
            options = formattedOptions(values = FLASH_DURATIONS, unitRes = R.string.milliseconds_value),
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
        ReaderChoiceRow(
            choice = SettingsReaderChoice.FLASH_INTERVAL,
            options = pluralOptions(values = FLASH_INTERVALS, labelRes = R.plurals.pages_plural),
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
        ReaderChoiceRow(
            choice = SettingsReaderChoice.FLASH_COLOR,
            options = labeledOptions(FLASH_COLORS),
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
        options =
            SettingsReaderOptions(
                values = AUTO_SCROLL_SPEEDS.toList(),
                labels = AUTO_SCROLL_SPEEDS.map { speed -> "$speed" },
            ),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.AUTO_FLIP_INTERVAL,
        options = pluralOptions(values = AUTO_FLIP_INTERVALS, labelRes = R.plurals.seconds_plural),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.AUTOMATION_DURATION,
        options = durationOptions(AUTOMATION_DURATIONS),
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
        options = labeledOptions(TAP_ZONES),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.PAGER_INVERT_TAPS,
        options = labeledOptions(INVERT_TAPS),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.SCALE_TYPE,
        options = labeledOptions(SCALE_TYPES),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )

    if (hasDisplayCutout()) {
        ReaderChoiceRow(
            choice = SettingsReaderChoice.PAGER_CUTOUT,
            options = labeledOptions(PAGER_CUTOUTS),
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
        options = labeledOptions(ZOOM_STARTS),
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
        options = labeledOptions(TAP_ZONES),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.WEBTOON_INVERT_TAPS,
        options = labeledOptions(INVERT_TAPS),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.HIDE_THRESHOLD,
        options = labeledOptions(HIDE_THRESHOLDS),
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
        options = formattedOptions(values = SIDE_PADDINGS, unitRes = R.string.percent_value),
        reader = reader,
        onEvent = onEvent,
        marks = marks,
    )
    ReaderChoiceRow(
        choice = SettingsReaderChoice.WEBTOON_PAGE_LAYOUT,
        options = labeledOptions(WEBTOON_PAGE_LAYOUTS),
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
        options = formattedOptions(values = PAGE_GAPS, unitRes = R.string.dp_value),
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
        options = pluralOptions(values = PRELOAD_SIZES, labelRes = R.plurals.pages_plural),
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
            options = formattedOptions(values = VERTICAL_SEEKBAR_HEIGHTS, unitRes = R.string.percent_value),
            reader = reader,
            onEvent = onEvent,
            marks = marks,
        )
        ReaderChoiceRow(
            choice = SettingsReaderChoice.VERTICAL_SEEKBAR_SIDE,
            options = labeledOptions(VERTICAL_SEEKBAR_SIDES),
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
