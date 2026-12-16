package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsCategory
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsTopBar
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

private val NOVELS_TAB_VALUES = listOf(0, 1, 2)
private val ALIGNMENT_VALUES = listOf(0, 1, 2)

@Composable
fun SettingsAppearanceContent(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = { SettingsTopBar(titleRes = R.string.settings_appearance, onBack = onBack) },
    ) { padding ->
        Column(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState()),
        ) {
            ThemeSection(state = state, onEvent = onEvent)
            StyleSection(state = state, onEvent = onEvent)
            TypographySection(state = state, onEvent = onEvent)
            NavigationSection(state = state, onEvent = onEvent)
        }
    }
}

@Composable
private fun ThemeSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    SettingsCategory(titleRes = R.string.app_theme)

    val lightThemes = Themes.entries

    SettingsChoiceRow(
        titleRes = DesignSystemR.string.light_theme,
        options = lightThemes.map { stringResource(it.nameRes) },
        selectedIndex = lightThemes.indexOf(state.lightTheme),
        onSelect = { index -> onEvent(SettingsEvent.LightThemeChanged(lightThemes[index])) },
    )

    val darkThemes = Themes.darkThemeChoices

    SettingsChoiceRow(
        titleRes = DesignSystemR.string.dark_theme,
        options = darkThemes.map { stringResource(it.darkNameRes) },
        selectedIndex = darkThemes.indexOf(state.darkTheme),
        onSelect = { index -> onEvent(SettingsEvent.DarkThemeChanged(darkThemes[index])) },
    )

    val nightModes = ThemeNightMode.entries

    SettingsChoiceRow(
        titleRes = R.string.theme_mode,
        options =
            nightModes.map { mode ->
                when (mode) {
                    ThemeNightMode.FOLLOW_SYSTEM -> stringResource(DesignSystemR.string.follow_system_theme)
                    ThemeNightMode.LIGHT -> stringResource(DesignSystemR.string.light_theme)
                    ThemeNightMode.DARK -> stringResource(DesignSystemR.string.dark_theme)
                }
            },
        selectedIndex = nightModes.indexOf(state.nightMode),
        onSelect = { index -> onEvent(SettingsEvent.NightModeChanged(nightModes[index])) },
    )

    SettingsSwitchRow(
        titleRes = R.string.pure_black_dark_mode,
        checked = state.isAmoled,
        enabled = state.nightMode != ThemeNightMode.LIGHT,
        onCheckedChange = { onEvent(SettingsEvent.AmoledChanged(it)) },
    )
}

@Composable
private fun StyleSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    SettingsCategory(titleRes = R.string.appearance_style)

    val contrasts = ThemeContrast.entries

    SettingsChoiceRow(
        titleRes = DesignSystemR.string.color_contrast,
        options =
            contrasts.map { contrast ->
                when (contrast) {
                    ThemeContrast.STANDARD -> stringResource(DesignSystemR.string.contrast_standard)
                    ThemeContrast.MEDIUM -> stringResource(DesignSystemR.string.contrast_medium)
                    ThemeContrast.HIGH -> stringResource(DesignSystemR.string.contrast_high)
                }
            },
        selectedIndex = contrasts.indexOf(state.contrast),
        onSelect = { index -> onEvent(SettingsEvent.ContrastChanged(contrasts[index])) },
    )

    val corners = ThemeCorners.entries

    SettingsChoiceRow(
        titleRes = DesignSystemR.string.corner_style,
        options =
            corners.map { corner ->
                when (corner) {
                    ThemeCorners.ROUNDED -> stringResource(DesignSystemR.string.corners_rounded)
                    ThemeCorners.MORE_ROUNDED -> stringResource(DesignSystemR.string.corners_more_rounded)
                    ThemeCorners.SQUARE -> stringResource(DesignSystemR.string.corners_square)
                }
            },
        selectedIndex = corners.indexOf(state.corners),
        onSelect = { index -> onEvent(SettingsEvent.CornersChanged(corners[index])) },
    )
}

@Composable
private fun TypographySection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    val fonts = ThemeFont.entries

    SettingsChoiceRow(
        titleRes = DesignSystemR.string.app_font,
        summaryRes = DesignSystemR.string.app_font_summary,
        options =
            fonts.map { font ->
                when (font) {
                    ThemeFont.SYSTEM -> stringResource(DesignSystemR.string.font_system)
                    ThemeFont.ROUNDED -> stringResource(DesignSystemR.string.font_rounded)
                    ThemeFont.SERIF -> stringResource(DesignSystemR.string.font_serif)
                }
            },
        selectedIndex = fonts.indexOf(state.font),
        onSelect = { index -> onEvent(SettingsEvent.FontChanged(fonts[index])) },
    )

    val densities = ThemeDensity.entries

    SettingsChoiceRow(
        titleRes = DesignSystemR.string.ui_density,
        options =
            densities.map { density ->
                when (density) {
                    ThemeDensity.SPACIOUS -> stringResource(DesignSystemR.string.ui_density_spacious)
                    ThemeDensity.COMFORTABLE -> stringResource(DesignSystemR.string.ui_density_comfortable)
                    ThemeDensity.COMPACT -> stringResource(DesignSystemR.string.ui_density_compact)
                }
            },
        selectedIndex = densities.indexOf(state.density),
        onSelect = { index -> onEvent(SettingsEvent.DensityChanged(densities[index])) },
    )

    SettingsSwitchRow(
        titleRes = DesignSystemR.string.reduce_motion,
        summaryRes = DesignSystemR.string.reduce_motion_summary,
        checked = state.isReduceMotion,
        onCheckedChange = { onEvent(SettingsEvent.ReduceMotionChanged(it)) },
    )
}

@Composable
private fun NavigationSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
) {
    SettingsCategory(titleRes = R.string.navigation)

    SettingsSwitchRow(
        titleRes = R.string.hide_bottom_nav,
        summaryRes = R.string.hides_on_scroll,
        checked = state.isBottomNavAutoHideEnabled,
        onCheckedChange = { onEvent(SettingsEvent.HideBottomNavOnScrollChanged(it)) },
    )

    SettingsChoiceRow(
        titleRes = R.string.novels_tab,
        summaryRes = R.string.novels_tab_summary,
        options =
            NOVELS_TAB_VALUES.map { value ->
                when (value) {
                    PreferenceValues.NOVELS_TAB_ALWAYS -> stringResource(R.string.always)
                    PreferenceValues.NOVELS_TAB_NEVER -> stringResource(R.string.never)
                    else -> stringResource(R.string.automatic)
                }
            },
        selectedIndex = NOVELS_TAB_VALUES.indexOf(state.novelsTab).takeIf { it >= 0 } ?: 0,
        onSelect = { index -> onEvent(SettingsEvent.NovelsTabChanged(NOVELS_TAB_VALUES[index])) },
    )

    val sideNavModes = PreferenceValues.SideNavMode.entries

    SettingsChoiceRow(
        titleRes = R.string.use_side_navigation,
        summaryRes = R.string.by_default_side_nav_info,
        options =
            sideNavModes.map { mode ->
                when (mode) {
                    PreferenceValues.SideNavMode.DEFAULT -> stringResource(R.string.default_behavior)
                    PreferenceValues.SideNavMode.NEVER -> stringResource(R.string.never)
                    PreferenceValues.SideNavMode.ALWAYS -> stringResource(R.string.always)
                }
            },
        selectedIndex = sideNavModes.indexOf(state.sideNavMode),
        onSelect = { index -> onEvent(SettingsEvent.SideNavModeChanged(sideNavModes[index])) },
    )

    SettingsSwitchRow(
        titleRes = R.string.expand_side_navigation,
        checked = state.isSideNavExpanded,
        onCheckedChange = { onEvent(SettingsEvent.SideNavExpandedChanged(it)) },
    )

    SettingsChoiceRow(
        titleRes = R.string.side_nav_icon_alignment,
        options =
            ALIGNMENT_VALUES.map { value ->
                when (value) {
                    0 -> stringResource(R.string.top)
                    1 -> stringResource(R.string.center)
                    else -> stringResource(R.string.bottom)
                }
            },
        selectedIndex = ALIGNMENT_VALUES.indexOf(state.sideNavIconAlignment).takeIf { it >= 0 } ?: 1,
        onSelect = { index -> onEvent(SettingsEvent.SideNavIconAlignmentChanged(ALIGNMENT_VALUES[index])) },
    )
}

@Preview
@Composable
private fun SettingsAppearancePreview() {
    TachiTheme(dynamicColor = false) {
        SettingsAppearanceContent(state = SettingsUiState(), onEvent = {}, onBack = {})
    }
}
