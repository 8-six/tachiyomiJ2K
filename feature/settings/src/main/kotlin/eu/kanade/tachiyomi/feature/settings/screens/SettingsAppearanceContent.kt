package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsInfoText
import eu.kanade.tachiyomi.feature.settings.components.SettingsLabelRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsScaffold
import eu.kanade.tachiyomi.feature.settings.components.SettingsSliderRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsThemePicker
import eu.kanade.tachiyomi.feature.settings.components.pairNameRes
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.value
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

private val DEFAULTS = SettingsUiState()
private val ANIMATION_SPEEDS = 50..200
private const val ANIMATION_SPEED_STEP = 25
private val DISPLAY_SCALES = 80..120
private const val DISPLAY_SCALE_STEP = 5

@Composable
fun SettingsAppearanceContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    highlightKey: String? = null,
) {
    val marks = rememberSettingsMarks(state = state, onEvent = onEvent, highlightKey = highlightKey)

    SettingsScaffold(
        titleRes = R.string.settings_appearance,
        onBack = onBack,
        modifier = modifier,
    ) { padding ->
        TachiCardGroups(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            ThemeSection(state = state, onEvent = onEvent, marks = marks)
            SizeAndMotionSection(state = state, onEvent = onEvent, marks = marks)
            NavigationSection(state = state, onEvent = onEvent, marks = marks)
            ShortcutsSection(state = state, onEvent = onEvent, marks = marks)
            LanguageAndDateSection(state = state, onEvent = onEvent, marks = marks)
            AdvancedAppearanceSection(state = state, onEvent = onEvent, marks = marks)
            TachiGroupBreak()
            SettingsInfoText(textRes = R.string.settings_modified_hint)
        }
    }
}

@Composable
private fun ThemeSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val lightName = stringResource(state.lightTheme.nameRes)
    val darkName = stringResource(state.darkTheme.darkNameRes)

    SettingsCategory(titleRes = R.string.app_theme)
    SettingsLabelRow(
        item = SettingsItems.colorTheme,
        defaultLabel = stringResource(state.defaultTheme.pairNameRes),
        marks = marks,
        // J2K's own names of the two halves, which the short name on the card leaves out.
        value =
            if (lightName == darkName) lightName else stringResource(R.string.theme_pair_names, lightName, darkName),
    )
    SettingsThemePicker(state = state, onSelect = { theme -> onEvent(SettingsEvent.ThemeChanged(theme)) })
    ThemeModeRow(state = state, onEvent = onEvent, marks = marks)
    SettingsSwitchRow(
        item = SettingsItems.amoled,
        checked = state.isAmoled,
        onCheckedChange = { onEvent(SettingsEvent.AmoledChanged(it)) },
        marks = marks,
        enabled = state.nightMode != ThemeNightMode.LIGHT,
    )
}

@Composable
private fun ThemeModeRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val modes = ThemeNightMode.entries

    SettingsChoiceRow(
        item = SettingsItems.nightMode,
        choice =
            SettingsChoice(
                options =
                    modes.map { mode ->
                        when (mode) {
                            ThemeNightMode.FOLLOW_SYSTEM -> stringResource(R.string.theme_mode_auto)
                            ThemeNightMode.LIGHT -> stringResource(R.string.theme_mode_light)
                            ThemeNightMode.DARK -> stringResource(R.string.theme_mode_dark)
                        }
                    },
                selectedIndex = modes.indexOf(state.nightMode),
                defaultIndex = modes.indexOf(DEFAULTS.nightMode),
            ),
        onSelect = { index -> onEvent(SettingsEvent.NightModeChanged(modes[index])) },
        marks = marks,
    )
}

@Composable
private fun SizeAndMotionSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.size_and_motion)
    FontRow(state = state, onEvent = onEvent, marks = marks)
    SettingsSliderRow(
        item = SettingsItems.displayScale,
        value = state.displayScale,
        range = DISPLAY_SCALES,
        step = DISPLAY_SCALE_STEP,
        defaultValue = DEFAULTS.displayScale,
        labelRes = R.plurals.percent_value,
        onValueChange = { onEvent(SettingsEvent.DisplayScaleChanged(it)) },
        marks = marks,
    )
    SettingsSliderRow(
        item = SettingsItems.animationSpeed,
        value = state.animationSpeed,
        range = ANIMATION_SPEEDS,
        step = ANIMATION_SPEED_STEP,
        defaultValue = DEFAULTS.animationSpeed,
        labelRes = R.plurals.percent_value,
        onValueChange = { onEvent(SettingsEvent.AnimationSpeedChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.reduceMotion,
        checked = state.isReduceMotion,
        onCheckedChange = { onEvent(SettingsEvent.ReduceMotionChanged(it)) },
        marks = marks,
    )
}

@Composable
private fun FontRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val fonts = ThemeFont.entries

    SettingsChoiceRow(
        item = SettingsItems.font,
        choice =
            SettingsChoice(
                options =
                    fonts.map { font ->
                        when (font) {
                            ThemeFont.SYSTEM -> stringResource(DesignSystemR.string.font_system)
                            ThemeFont.ROUNDED -> stringResource(DesignSystemR.string.font_rounded)
                            ThemeFont.SERIF -> stringResource(DesignSystemR.string.font_serif)
                        }
                    },
                selectedIndex = fonts.indexOf(state.font),
                defaultIndex = fonts.indexOf(DEFAULTS.font),
            ),
        onSelect = { index -> onEvent(SettingsEvent.FontChanged(fonts[index])) },
        marks = marks,
    )
}

@Preview
@Composable
private fun SettingsAppearancePreview() {
    TachiTheme(dynamicColor = false) {
        SettingsAppearanceContent(
            state =
                SettingsUiState(
                    lightTheme = Themes.TOKYO_NIGHT,
                    darkTheme = Themes.TOKYO_NIGHT,
                    modifiedKeys = setOf(SettingsItems.colorTheme.key),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
