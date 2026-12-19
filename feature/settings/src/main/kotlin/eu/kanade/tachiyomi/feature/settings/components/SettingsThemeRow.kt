package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.core.designsystem.theme.Themes

/**
 * One row of J2K's theme picker. [selected] is null when the app is forced into the other mode, where J2K marks no
 * theme of this row; [isDimmed] fades the mark of the row the app does not show now.
 */
@Immutable
internal data class SettingsThemeRow(
    val themes: List<Themes>,
    val selected: Themes?,
    val isDark: Boolean,
    val isAmoled: Boolean,
    val isDimmed: Boolean,
)
