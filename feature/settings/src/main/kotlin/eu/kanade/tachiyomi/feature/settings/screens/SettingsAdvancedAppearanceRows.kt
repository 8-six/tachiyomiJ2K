package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeColorSpec
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeContrast
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.designsystem.theme.ThemePaletteStyle
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoice
import eu.kanade.tachiyomi.feature.settings.components.SettingsChoiceRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsExpandableHeader
import eu.kanade.tachiyomi.feature.settings.components.SettingsExpandableRow
import eu.kanade.tachiyomi.feature.settings.components.SettingsMarks
import eu.kanade.tachiyomi.feature.settings.components.SettingsSwitchRow
import eu.kanade.tachiyomi.feature.settings.components.titleRes
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.core.designsystem.R as DesignSystemR

private val DEFAULTS = SettingsUiState()
private val ADVANCED_KEYS = SettingsItems.advancedAppearance.map { item -> item.key }.toSet()

/** The color and shape rows most people never touch, folded under one header until it is tapped or searched for. */
@Composable
internal fun AdvancedAppearanceSection(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
    var isExpanded by rememberSaveable { mutableStateOf(marks.highlightKey in ADVANCED_KEYS) }

    TachiGroupBreak()
    SettingsExpandableHeader(
        titleRes = R.string.advanced_appearance,
        summaryRes = R.string.advanced_appearance_summary,
        isExpanded = isExpanded,
        isModified = marks.modifiedKeys.any { key -> key in ADVANCED_KEYS },
        onToggle = { isExpanded = !isExpanded },
    )
    SettingsExpandableRow(isExpanded = isExpanded) { ContrastRow(state = state, onEvent = onEvent, marks = marks) }
    SettingsExpandableRow(isExpanded = isExpanded) { PaletteRow(state = state, onEvent = onEvent, marks = marks) }
    // The specification only shapes generated palettes, so the theme's own colors have nothing to pick.
    SettingsExpandableRow(isExpanded = isExpanded && state.paletteStyle != ThemePaletteStyle.ORIGINAL) {
        ColorSpecRow(state = state, onEvent = onEvent, marks = marks)
    }

    SettingsExpandableRow(isExpanded = isExpanded) { CornersRow(state = state, onEvent = onEvent, marks = marks) }
    SettingsExpandableRow(isExpanded = isExpanded) { DensityRow(state = state, onEvent = onEvent, marks = marks) }
    SettingsExpandableRow(isExpanded = isExpanded) {
        SettingsSwitchRow(
            item = SettingsItems.largeToolbar,
            checked = state.isLargeToolbar,
            onCheckedChange = { onEvent(SettingsEvent.LargeToolbarChanged(it)) },
            marks = marks,
        )
    }

    SettingsExpandableRow(isExpanded = isExpanded) {
        SettingsSwitchRow(
            item = SettingsItems.settingsIcons,
            checked = state.isSettingsIconsVisible,
            onCheckedChange = { onEvent(SettingsEvent.SettingsIconsChanged(it)) },
            marks = marks,
        )
    }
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
private fun PaletteRow(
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
}

@Composable
private fun ColorSpecRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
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

@Composable
private fun CornersRow(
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
}

@Composable
private fun DensityRow(
    state: SettingsUiState,
    onEvent: (SettingsEvent) -> Unit,
    marks: SettingsMarks,
) {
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
