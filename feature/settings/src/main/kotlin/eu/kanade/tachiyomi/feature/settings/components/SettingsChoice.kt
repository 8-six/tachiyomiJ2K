package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Immutable

/** The labels of a choice row; [defaultIndex] names the default in the restore button's description. */
@Immutable
internal data class SettingsChoice(
    val options: List<String>,
    val selectedIndex: Int,
    val defaultIndex: Int,
)
