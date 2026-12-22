package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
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
import eu.kanade.tachiyomi.feature.settings.components.SettingsThemeRow
import eu.kanade.tachiyomi.feature.settings.components.rememberSettingsMarks
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

private val NOVELS_TAB_VALUES = listOf(0, 1, 2)
private val ALIGNMENT_VALUES = listOf(0, 1, 2)
private val NAV_LABEL_VALUES = listOf(0, 1, 2)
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
            StyleSection(state = state, onEvent = onEvent, marks = marks)
            DetailsPageSection(state = state, onEvent = onEvent, marks = marks)
            NavigationSection(state = state, onEvent = onEvent, marks = marks)
        }
    }
}

@Composable
private fun ThemeSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val isAppDark = LocalTachiAppearance.current.isDark
    // Like J2K, Monet is offered only where dynamic color works, and it is then the default theme.
    val defaultTheme = if (state.isDynamicColorAvailable) Themes.MONET else Themes.DEFAULT
    val offered = { theme: Themes -> theme != Themes.MONET || state.isDynamicColorAvailable }

    SettingsCategory(titleRes = R.string.app_theme)

    SettingsLabelRow(
        item = SettingsItems.lightTheme,
        defaultLabel = stringResource(defaultTheme.nameRes),
        marks = marks,
    )
    SettingsThemePicker(
        row =
            SettingsThemeRow(
                themes = Themes.entries.filter(offered),
                selected = state.lightTheme.takeIf { state.nightMode != ThemeNightMode.DARK },
                isDark = false,
                isAmoled = false,
                isDimmed = isAppDark,
            ),
        onSelect = { theme -> onEvent(SettingsEvent.LightThemeChanged(theme)) },
    )

    SettingsLabelRow(
        item = SettingsItems.darkTheme,
        defaultLabel = stringResource(defaultTheme.darkNameRes),
        marks = marks,
    )
    SettingsThemePicker(
        row =
            SettingsThemeRow(
                themes = Themes.darkThemeChoices.filter(offered),
                selected = state.darkTheme.takeIf { state.nightMode != ThemeNightMode.LIGHT },
                isDark = true,
                isAmoled = state.isAmoled,
                isDimmed = !isAppDark,
            ),
        onSelect = { theme -> onEvent(SettingsEvent.DarkThemeChanged(theme)) },
    )

    SettingsSwitchRow(
        item = SettingsItems.followSystemTheme,
        checked = state.nightMode == ThemeNightMode.FOLLOW_SYSTEM,
        onCheckedChange = { isEnabled ->
            onEvent(SettingsEvent.FollowSystemThemeChanged(isEnabled = isEnabled, isSystemDark = isAppDark))
        },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.amoled,
        checked = state.isAmoled,
        onCheckedChange = { onEvent(SettingsEvent.AmoledChanged(it)) },
        marks = marks,
        enabled = state.nightMode != ThemeNightMode.LIGHT,
    )

    ContrastRow(state = state, onEvent = onEvent, marks = marks)
    PaletteRows(state = state, onEvent = onEvent, marks = marks)
}

@Composable
private fun PaletteRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val styles = ThemePaletteStyle.entries

    SettingsChoiceRow(
        item = SettingsItems.paletteStyle,
        choice =
            SettingsChoice(
                options =
                    stringArrayResource(R.array.palette_styles).toList(),
                selectedIndex = styles.indexOf(state.paletteStyle),
                defaultIndex = styles.indexOf(DEFAULTS.paletteStyle),
            ),
        onSelect = { index -> onEvent(SettingsEvent.PaletteStyleChanged(styles[index])) },
        marks = marks,
    )

    // The specification only shapes generated palettes, so the theme's own colors have nothing to pick.
    if (state.paletteStyle != ThemePaletteStyle.ORIGINAL) {
        val specs = ThemeColorSpec.entries

        SettingsChoiceRow(
            item = SettingsItems.colorSpec,
            choice =
                SettingsChoice(
                    options = listOf("Spec 2021", "Spec 2025"),
                    selectedIndex = specs.indexOf(state.colorSpec),
                    defaultIndex = specs.indexOf(DEFAULTS.colorSpec),
                ),
            onSelect = { index -> onEvent(SettingsEvent.ColorSpecChanged(specs[index])) },
            marks = marks,
        )
    }
}

@Composable
private fun StyleSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.appearance_style)

    StyleChoiceRows(state = state, onEvent = onEvent, marks = marks)
    SizeAndSpeedRows(state = state, onEvent = onEvent, marks = marks)

    SettingsSwitchRow(
        item = SettingsItems.largeToolbar,
        checked = state.isLargeToolbar,
        onCheckedChange = { onEvent(SettingsEvent.LargeToolbarChanged(it)) },
        marks = marks,
    )

    SettingsSwitchRow(
        item = SettingsItems.reduceMotion,
        checked = state.isReduceMotion,
        onCheckedChange = { onEvent(SettingsEvent.ReduceMotionChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.settingsIcons,
        checked = state.isSettingsIconsVisible,
        onCheckedChange = { onEvent(SettingsEvent.SettingsIconsChanged(it)) },
        marks = marks,
    )
    SettingsInfoText(textRes = R.string.settings_modified_hint)
}

@Composable
private fun SizeAndSpeedRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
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
}

@Composable
private fun ContrastRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val contrasts = ThemeContrast.entries

    SettingsChoiceRow(
        item = SettingsItems.contrast,
        choice =
            SettingsChoice(
                options =
                    contrasts.map { contrast ->
                        when (contrast) {
                            ThemeContrast.STANDARD -> stringResource(DesignSystemR.string.contrast_standard)
                            ThemeContrast.MEDIUM -> stringResource(DesignSystemR.string.contrast_medium)
                            ThemeContrast.HIGH -> stringResource(DesignSystemR.string.contrast_high)
                        }
                    },
                selectedIndex = contrasts.indexOf(state.contrast),
                defaultIndex = contrasts.indexOf(DEFAULTS.contrast),
            ),
        onSelect = { index -> onEvent(SettingsEvent.ContrastChanged(contrasts[index])) },
        marks = marks,
    )
}

@Composable
private fun StyleChoiceRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val corners = ThemeCorners.entries

    SettingsChoiceRow(
        item = SettingsItems.corners,
        choice =
            SettingsChoice(
                options =
                    corners.map { corner ->
                        when (corner) {
                            ThemeCorners.ROUNDED -> stringResource(DesignSystemR.string.corners_rounded)
                            ThemeCorners.MORE_ROUNDED -> stringResource(DesignSystemR.string.corners_more_rounded)
                            ThemeCorners.SQUARE -> stringResource(DesignSystemR.string.corners_square)
                        }
                    },
                selectedIndex = corners.indexOf(state.corners),
                defaultIndex = corners.indexOf(DEFAULTS.corners),
            ),
        onSelect = { index -> onEvent(SettingsEvent.CornersChanged(corners[index])) },
        marks = marks,
    )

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

    val densities = ThemeDensity.entries

    SettingsChoiceRow(
        item = SettingsItems.density,
        choice =
            SettingsChoice(
                options =
                    densities.map { density ->
                        when (density) {
                            ThemeDensity.SPACIOUS -> stringResource(DesignSystemR.string.ui_density_spacious)
                            ThemeDensity.COMFORTABLE -> stringResource(DesignSystemR.string.ui_density_comfortable)
                            ThemeDensity.COMPACT -> stringResource(DesignSystemR.string.ui_density_compact)
                        }
                    },
                selectedIndex = densities.indexOf(state.density),
                defaultIndex = densities.indexOf(DEFAULTS.density),
            ),
        onSelect = { index -> onEvent(SettingsEvent.DensityChanged(densities[index])) },
        marks = marks,
    )
}

@Composable
private fun DetailsPageSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.details_page)
    SettingsSwitchRow(
        item = SettingsItems.mangaDetailsTheme,
        checked = state.isMangaDetailsThemed,
        onCheckedChange = { onEvent(SettingsEvent.MangaDetailsThemeChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.descriptionImages,
        checked = state.isDescriptionImagesRendered,
        onCheckedChange = { onEvent(SettingsEvent.DescriptionImagesChanged(it)) },
        marks = marks,
    )
    SettingsSwitchRow(
        item = SettingsItems.chapterMissingWarnings,
        checked = state.isChapterMissingWarningShown,
        onCheckedChange = { onEvent(SettingsEvent.ChapterMissingWarningsChanged(it)) },
        marks = marks,
    )
}

@Composable
private fun NavigationSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    SettingsCategory(titleRes = R.string.navigation)

    SettingsSwitchRow(
        item = SettingsItems.hideBottomNav,
        checked = state.isBottomNavAutoHideEnabled,
        onCheckedChange = { onEvent(SettingsEvent.HideBottomNavOnScrollChanged(it)) },
        marks = marks,
    )

    SettingsChoiceRow(
        item = SettingsItems.navLabels,
        choice =
            SettingsChoice(
                options =
                    listOf(
                        stringResource(R.string.always),
                        stringResource(R.string.nav_labels_selected),
                        stringResource(R.string.never),
                    ),
                selectedIndex = NAV_LABEL_VALUES.indexOf(state.navLabels).coerceAtLeast(0),
                defaultIndex = NAV_LABEL_VALUES.indexOf(DEFAULTS.navLabels),
            ),
        onSelect = { index -> onEvent(SettingsEvent.NavLabelsChanged(NAV_LABEL_VALUES[index])) },
        marks = marks,
    )

    SettingsChoiceRow(
        item = SettingsItems.novelsTab,
        choice =
            SettingsChoice(
                options =
                    NOVELS_TAB_VALUES.map { value ->
                        when (value) {
                            PreferenceValues.NOVELS_TAB_ALWAYS -> stringResource(R.string.always)
                            PreferenceValues.NOVELS_TAB_NEVER -> stringResource(R.string.never)
                            else -> stringResource(R.string.automatic)
                        }
                    },
                selectedIndex = NOVELS_TAB_VALUES.indexOf(state.novelsTab).coerceAtLeast(0),
                defaultIndex = NOVELS_TAB_VALUES.indexOf(DEFAULTS.novelsTab),
            ),
        onSelect = { index -> onEvent(SettingsEvent.NovelsTabChanged(NOVELS_TAB_VALUES[index])) },
        marks = marks,
    )

    SettingsSwitchRow(
        item = SettingsItems.floatingNavBar,
        checked = state.isFloatingNavBar,
        onCheckedChange = { onEvent(SettingsEvent.FloatingNavBarChanged(it)) },
        marks = marks,
    )

    SideNavigationRows(state = state, onEvent = onEvent, marks = marks)
}

@Composable
private fun SideNavigationRows(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    val sideNavModes = PreferenceValues.SideNavMode.entries

    SettingsChoiceRow(
        item = SettingsItems.sideNavMode,
        choice =
            SettingsChoice(
                options =
                    sideNavModes.map { mode ->
                        when (mode) {
                            PreferenceValues.SideNavMode.DEFAULT -> stringResource(R.string.default_behavior)
                            PreferenceValues.SideNavMode.NEVER -> stringResource(R.string.never)
                            PreferenceValues.SideNavMode.ALWAYS -> stringResource(R.string.always)
                        }
                    },
                selectedIndex = sideNavModes.indexOf(state.sideNavMode),
                defaultIndex = sideNavModes.indexOf(DEFAULTS.sideNavMode),
            ),
        onSelect = { index -> onEvent(SettingsEvent.SideNavModeChanged(sideNavModes[index])) },
        marks = marks,
    )

    SettingsSwitchRow(
        item = SettingsItems.sideNavExpanded,
        checked = state.isSideNavExpanded,
        onCheckedChange = { onEvent(SettingsEvent.SideNavExpandedChanged(it)) },
        marks = marks,
    )

    SettingsChoiceRow(
        item = SettingsItems.sideNavIconAlignment,
        choice =
            SettingsChoice(
                options =
                    ALIGNMENT_VALUES.map { value ->
                        when (value) {
                            0 -> stringResource(R.string.top)
                            1 -> stringResource(R.string.center)
                            else -> stringResource(R.string.bottom)
                        }
                    },
                selectedIndex = ALIGNMENT_VALUES.indexOf(state.sideNavIconAlignment).takeIf { it >= 0 } ?: 1,
                defaultIndex = ALIGNMENT_VALUES.indexOf(DEFAULTS.sideNavIconAlignment),
            ),
        onSelect = { index -> onEvent(SettingsEvent.SideNavIconAlignmentChanged(ALIGNMENT_VALUES[index])) },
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
                    lightTheme = Themes.DEFAULT,
                    darkTheme = Themes.TOKYO_NIGHT,
                    modifiedKeys = setOf(SettingsItems.darkTheme.key),
                ),
            onEvent = {},
            onBack = {},
        )
    }
}
