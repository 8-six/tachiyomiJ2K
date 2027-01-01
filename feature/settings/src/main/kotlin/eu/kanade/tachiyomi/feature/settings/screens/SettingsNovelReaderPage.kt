package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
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

/** The Novel tab of Settings > Reader: the `novel_*` defaults that the novel reader and its sheet share. */
@Composable
internal fun SettingsNovelReaderPage(
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
    padding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    TachiCardGroups(modifier = modifier.verticalScroll(rememberScrollState()).padding(padding)) {
        NovelModeSection(novel = novel, onEvent = onEvent, marks = marks)
        NovelThemeSection(novel = novel, onEvent = onEvent, marks = marks)
        NovelTextSection(novel = novel, onEvent = onEvent, marks = marks)
        NovelLayoutSection(novel = novel, onEvent = onEvent, marks = marks)
        SettingsCategory(titleRes = R.string.auto_scroll)
        NovelChoiceRow(
            choice = SettingsNovelChoice.AUTO_SCROLL_SPEED,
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
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.LINE_HEIGHT,
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.LETTER_SPACING,
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.ALIGNMENT,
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
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.PARAGRAPH_INDENT,
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.HORIZONTAL_MARGIN,
        novel = novel,
        onEvent = onEvent,
        marks = marks,
    )
    NovelChoiceRow(
        choice = SettingsNovelChoice.VERTICAL_MARGIN,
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
    novel: SettingsNovelState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val options = choice.options(LocalResources.current)

    SettingsChoiceRow(
        item = choice.item,
        choice = options.choice(stored = novel.value(choice), default = choice.default),
        onSelect = { index -> onEvent(SettingsEvent.NovelChoiceChanged(choice, options.values[index])) },
        marks = marks,
    )
}
