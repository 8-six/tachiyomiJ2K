@file:Suppress("TooManyFunctions") // One short function per list row of the page.

package eu.kanade.tachiyomi.feature.settings.screens

import android.content.res.Resources
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeFont
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.preferences.AppLanguage
import eu.kanade.tachiyomi.core.preferences.PreferenceValues
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.state.DATE_FORMAT_PATTERNS
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.formatDateSample
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

// The list rows of Settings > Appearance, for the page and for the settings search.

private val DEFAULTS = SettingsUiState()
internal val STARTING_TAB_VALUES = listOf(0, -1, -2, -3)
internal val NOVELS_TAB_VALUES = listOf(0, 1, 2)
internal val ALIGNMENT_VALUES = listOf(0, 1, 2)
internal val NAV_LABEL_VALUES = listOf(0, 1, 2)

/** J2K's own names of the light and the dark theme, which the short name on the picker's card leaves out. */
internal fun SettingsUiState.themeNames(resources: Resources): String {
    val lightName = resources.getString(lightTheme.nameRes)
    val darkName = resources.getString(darkTheme.darkNameRes)

    return if (lightName == darkName) lightName else resources.getString(R.string.theme_pair_names, lightName, darkName)
}

internal fun SettingsUiState.nightModeChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = nightMode, default = DEFAULTS.nightMode) { mode ->
        resources.getString(
            when (mode) {
                ThemeNightMode.FOLLOW_SYSTEM -> R.string.theme_mode_auto
                ThemeNightMode.LIGHT -> R.string.theme_mode_light
                ThemeNightMode.DARK -> R.string.theme_mode_dark
            },
        )
    }

internal fun SettingsUiState.appFontChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = font, default = DEFAULTS.font) { font ->
        resources.getString(
            when (font) {
                ThemeFont.SYSTEM -> DesignSystemR.string.font_system
                ThemeFont.ROUNDED -> DesignSystemR.string.font_rounded
                ThemeFont.SERIF -> DesignSystemR.string.font_serif
            },
        )
    }

internal fun SettingsUiState.novelsTabChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options =
            NOVELS_TAB_VALUES.map { value ->
                resources.getString(
                    when (value) {
                        PreferenceValues.NOVELS_TAB_ALWAYS -> R.string.always
                        PreferenceValues.NOVELS_TAB_NEVER -> R.string.never
                        else -> R.string.automatic
                    },
                )
            },
        selectedIndex = NOVELS_TAB_VALUES.indexOf(novelsTab).coerceAtLeast(0),
        defaultIndex = NOVELS_TAB_VALUES.indexOf(DEFAULTS.novelsTab),
    )

internal fun SettingsUiState.navLabelsChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = listOf(R.string.always, R.string.nav_labels_selected, R.string.never).map(resources::getString),
        selectedIndex = NAV_LABEL_VALUES.indexOf(navLabels).coerceAtLeast(0),
        defaultIndex = NAV_LABEL_VALUES.indexOf(DEFAULTS.navLabels),
    )

internal fun SettingsUiState.startingTabChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options =
            listOf(R.string.last_used_library_recents, R.string.library, R.string.recents, R.string.browse)
                .map(resources::getString),
        // J2K also stores 1 for "last used", from before Browse could be the start.
        selectedIndex = STARTING_TAB_VALUES.indexOf(startingTab).coerceAtLeast(0),
        defaultIndex = STARTING_TAB_VALUES.indexOf(DEFAULTS.startingTab),
    )

internal fun SettingsUiState.sideNavModeChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = sideNavMode, default = DEFAULTS.sideNavMode) { mode ->
        resources.getString(
            when (mode) {
                PreferenceValues.SideNavMode.DEFAULT -> R.string.default_behavior
                PreferenceValues.SideNavMode.NEVER -> R.string.never
                PreferenceValues.SideNavMode.ALWAYS -> R.string.always
            },
        )
    }

internal fun SettingsUiState.sideNavAlignmentChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = listOf(R.string.top, R.string.center, R.string.bottom).map(resources::getString),
        selectedIndex = ALIGNMENT_VALUES.indexOf(sideNavIconAlignment).takeIf { it >= 0 } ?: 1,
        defaultIndex = ALIGNMENT_VALUES.indexOf(DEFAULTS.sideNavIconAlignment),
    )

internal fun SettingsUiState.languageChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = appLanguage, default = DEFAULTS.appLanguage) { language ->
        resources.getString(
            when (language) {
                AppLanguage.SYSTEM -> R.string.system_default
                AppLanguage.ENGLISH -> R.string.language_english
                AppLanguage.PORTUGUESE_BRAZIL -> R.string.language_portuguese_brazil
            },
        )
    }

internal fun SettingsUiState.dateFormatChoice(resources: Resources): SettingsChoice {
    val locale = resources.configuration.locales[0]
    val systemDefault = resources.getString(R.string.system_default)

    return SettingsChoice(
        options =
            DATE_FORMAT_PATTERNS.map { pattern ->
                resources.getString(
                    R.string.date_format_option,
                    pattern.ifEmpty { systemDefault },
                    formatDateSample(pattern = pattern, millis = dateSampleMillis, locale = locale),
                )
            },
        selectedIndex = DATE_FORMAT_PATTERNS.indexOf(dateFormat).coerceAtLeast(0),
        defaultIndex = DATE_FORMAT_PATTERNS.indexOf(DEFAULTS.dateFormat),
    )
}

internal fun SettingsUiState.contrastChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = contrast, default = DEFAULTS.contrast) { contrast ->
        resources.getString(
            when (contrast) {
                ThemeContrast.STANDARD -> DesignSystemR.string.contrast_standard
                ThemeContrast.MEDIUM -> DesignSystemR.string.contrast_medium
                ThemeContrast.HIGH -> DesignSystemR.string.contrast_high
            },
        )
    }

internal fun SettingsUiState.paletteChoice(resources: Resources): SettingsChoice =
    SettingsChoice(
        options = resources.getStringArray(R.array.palette_styles).toList(),
        selectedIndex = ThemePaletteStyle.entries.indexOf(paletteStyle),
        defaultIndex = ThemePaletteStyle.entries.indexOf(DEFAULTS.paletteStyle),
    )

internal fun SettingsUiState.colorSpecChoice(): SettingsChoice =
    SettingsChoice(
        options = listOf("Spec 2021", "Spec 2025"),
        selectedIndex = ThemeColorSpec.entries.indexOf(colorSpec),
        defaultIndex = ThemeColorSpec.entries.indexOf(DEFAULTS.colorSpec),
    )

internal fun SettingsUiState.cornersChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = corners, default = DEFAULTS.corners) { corner ->
        resources.getString(
            when (corner) {
                ThemeCorners.ROUNDED -> DesignSystemR.string.corners_rounded
                ThemeCorners.MORE_ROUNDED -> DesignSystemR.string.corners_more_rounded
                ThemeCorners.SQUARE -> DesignSystemR.string.corners_square
            },
        )
    }

internal fun SettingsUiState.densityChoice(resources: Resources): SettingsChoice =
    entryChoice(selected = density, default = DEFAULTS.density) { density ->
        resources.getString(
            when (density) {
                ThemeDensity.SPACIOUS -> DesignSystemR.string.ui_density_spacious
                ThemeDensity.COMFORTABLE -> DesignSystemR.string.ui_density_comfortable
                ThemeDensity.COMPACT -> DesignSystemR.string.ui_density_compact
            },
        )
    }

/** A list row over every entry of an enum, in its order. */
internal inline fun <reified T : Enum<T>> entryChoice(
    selected: T,
    default: T,
    label: (T) -> String,
): SettingsChoice =
    SettingsChoice(
        options = enumValues<T>().map(label),
        selectedIndex = selected.ordinal,
        defaultIndex = default.ordinal,
    )
