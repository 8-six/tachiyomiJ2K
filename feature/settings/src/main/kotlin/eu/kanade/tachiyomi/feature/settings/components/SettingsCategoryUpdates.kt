package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.runtime.Immutable

/** The categories row of global updates: each category by its stored id, with the included and excluded ids. */
@Immutable
internal data class SettingsCategoryUpdates(
    val categories: List<Pair<String, String>>,
    val included: Set<String>,
    val excluded: Set<String>,
)

internal fun SettingsCategoryUpdates.names(ids: Set<String>): List<String> =
    categories.filter { (id, _) -> id in ids }.map { (_, name) -> name }
