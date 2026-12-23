package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsReaderOptions
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelChoice
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelColor
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelState
import eu.kanade.tachiyomi.feature.settings.state.SettingsNovelToggle
import eu.kanade.tachiyomi.feature.settings.state.isOn
import eu.kanade.tachiyomi.feature.settings.state.value

// novel_reading_mode's paged value, the only mode that turns pages.
private const val READING_MODE_PAGED = 2

// NovelReaderTheme.CUSTOM, the only theme that reads the custom colors.
private const val THEME_CUSTOM = 5

private val COLOR_KEYS = SettingsNovelColor.entries.map { color -> color.item.key }

private const val TENTHS = 10f
private const val HUNDREDTHS = 100f

private val READING_MODES =
    indexed(R.string.novel_mode_continuous, R.string.novel_mode_chapter, R.string.novel_mode_paged)

// In the order of the novel reader's NovelReaderTheme, which stores its position.
private val THEMES =
    indexed(
        R.string.app_theme,
        R.string.novel_theme_light,
        R.string.novel_theme_sepia,
        R.string.novel_theme_dark,
        R.string.black,
        R.string.novel_theme_custom,
        R.string.e_ink,
    )

private val ALIGNMENTS = indexed(R.string.left, R.string.center, R.string.right, R.string.novel_justify)

// The reader sheet's slider ranges, so a value set there is always in the list.
private val TEXT_SIZES = 12..36
private val LINE_HEIGHTS = 10..25
private val LETTER_SPACINGS = -5..20
private val PARAGRAPH_SPACINGS = 0..20
private val INDENTS = 0..40
private val MARGINS = 0..64
private val AUTO_SCROLL_SPEEDS = 1..10

/** The Novel tab of Settings > Reader: the `novel_*` defaults that the novel reader and its sheet share. */
@Composable
internal fun SettingsNovelReaderPage(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
) {
    TachiCardGroups(modifier = modifier.verticalScroll(rememberScrollState())) {
        NovelModeSection(novel = novel, onEvent = onEvent, marks = marks)
        NovelThemeSection(novel = novel, onEvent = onEvent, marks = marks)
        NovelTextSection(novel = novel, onEvent = onEvent, marks = marks)
        NovelLayoutSection(novel = novel, onEvent = onEvent, marks = marks)
        SettingsCategory(titleRes = R.string.auto_scroll)
        NovelChoiceRow(
            choice = SettingsNovelChoice.AUTO_SCROLL_SPEED,
            options =
                SettingsReaderOptions(
                    values = AUTO_SCROLL_SPEEDS.toList(),
                    labels = AUTO_SCROLL_SPEEDS.map { speed -> "$speed" },
                ),
            novel = novel,
            onEvent = onEvent,
            marks = marks,
        )
        SettingsCategory(titleRes = R.string.navigation)
        NovelSwitchRow(toggle = SettingsNovelToggle.VOLUME_KEYS, novel = novel, onEvent = onEvent, marks = marks)

        if (novel.isOn(SettingsNovelToggle.VOLUME_KEYS)) {
            NovelSwitchRow(
                toggle = SettingsNovelToggle.INVERT_VOLUME_KEYS,
                novel = novel,
                onEvent = onEvent,
                marks = marks,
            )
        }
    }
}

@Composable
private fun NovelModeSection(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.reader_mode_and_screen)
    NovelChoiceRow(
        choice = SettingsNovelChoice.READING_MODE,
        options = labeledOptions(READING_MODES),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )

    // As in J2K, page animation only means something to the paged mode.
    if (novel.value(SettingsNovelChoice.READING_MODE) == READING_MODE_PAGED) {
        NovelSwitchRow(toggle = SettingsNovelToggle.PAGE_ANIMATION, novel = novel, onEvent = onEvent, marks = marks)
    }

    NovelSwitchRow(toggle = SettingsNovelToggle.KEEP_SCREEN_ON, novel = novel, onEvent = onEvent, marks = marks)
}

@Composable
private fun NovelThemeSection(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.novel_theme)
    NovelChoiceRow(
        choice = SettingsNovelChoice.THEME,
        options = labeledOptions(THEMES),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )

    // As in J2K, the colors only mean something to the custom theme; a search hit still shows its row.
    if (novel.value(SettingsNovelChoice.THEME) == THEME_CUSTOM || marks.highlightKey in COLOR_KEYS) {
        SettingsNovelColorRows(novel = novel, onEvent = onEvent, marks = marks)
    }
}

@Composable
private fun NovelTextSection(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.novel_text)
    SettingsNovelFontRows(novel = novel, onEvent = onEvent, marks = marks)
    NovelChoiceRow(
        choice = SettingsNovelChoice.TEXT_SIZE,
        options = scaledOptions(values = TEXT_SIZES, formatRes = R.string.sp_value, divisor = null),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.LINE_HEIGHT,
        options = scaledOptions(values = LINE_HEIGHTS, formatRes = R.string.times_value, divisor = TENTHS),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.LETTER_SPACING,
        options = scaledOptions(values = LETTER_SPACINGS, formatRes = R.string.em_fine_value, divisor = HUNDREDTHS),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.ALIGNMENT,
        options = labeledOptions(ALIGNMENTS),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelSwitchRow(toggle = SettingsNovelToggle.HYPHENATION, novel = novel, onEvent = onEvent, marks = marks)
    NovelSwitchRow(toggle = SettingsNovelToggle.BIONIC_READING, novel = novel, onEvent = onEvent, marks = marks)
}

@Composable
private fun NovelLayoutSection(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.novel_layout)
    NovelChoiceRow(
        choice = SettingsNovelChoice.PARAGRAPH_SPACING,
        options = scaledOptions(values = PARAGRAPH_SPACINGS, formatRes = R.string.em_value, divisor = TENTHS),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.PARAGRAPH_INDENT,
        options = scaledOptions(values = INDENTS, formatRes = R.string.em_value, divisor = TENTHS),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.HORIZONTAL_MARGIN,
        options = scaledOptions(values = MARGINS, formatRes = R.string.dp_value, divisor = null),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.VERTICAL_MARGIN,
        options = scaledOptions(values = MARGINS, formatRes = R.string.dp_value, divisor = null),
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
}

@Composable
private fun NovelSwitchRow(
    toggle: SettingsNovelToggle,
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsSwitchRow(
        item = toggle.item,
        checked = novel.isOn(toggle),
        onCheckedChange = { isEnabled -> onEvent(SettingsEvent.NovelToggleChanged(toggle, isEnabled)) },
        marks = marks,
    )
}

@Composable
private fun NovelChoiceRow(
    choice: SettingsNovelChoice,
    options: SettingsReaderOptions,
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsChoiceRow(
        item = choice.item,
        choice =
            SettingsChoice(
                options = options.labels,
                // A value the list does not offer shows the first option, as on the manga tab.
                selectedIndex = options.values.indexOf(novel.value(choice)).coerceAtLeast(0),
                defaultIndex = options.values.indexOf(choice.default),
            ),
        onSelect = { index -> onEvent(SettingsEvent.NovelChoiceChanged(choice, options.values[index])) },
        marks = marks,
    )
}

// formatRes formats each stored value, divided by divisor first for values stored in tenths or hundredths.
@Composable
@ReadOnlyComposable
private fun scaledOptions(
    values: IntRange,
    @StringRes formatRes: Int,
    divisor: Float?,
): SettingsReaderOptions =
    SettingsReaderOptions(
        values = values.toList(),
        labels =
            values.map { value ->
                if (divisor == null) stringResource(formatRes, value) else stringResource(formatRes, value / divisor)
            },
    )
