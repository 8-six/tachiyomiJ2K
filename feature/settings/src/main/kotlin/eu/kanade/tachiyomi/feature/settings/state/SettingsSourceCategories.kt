package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/**
 * The source category rows, whose dialogs belong to another feature: [active] is the category of the global search,
 * blank for every source.
 */
@Immutable
data class SettingsSourceCategories(
    val active: String = "",
    val onManage: () -> Unit = {},
    val onPick: () -> Unit = {},
)
