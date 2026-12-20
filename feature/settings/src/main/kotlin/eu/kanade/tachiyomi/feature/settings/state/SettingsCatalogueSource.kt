package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** A catalogue source as "Match enabled sources" lists it; [language] is J2K's raw language code. */
@Immutable
data class SettingsCatalogueSource(
    val id: Long,
    val name: String,
    val language: String,
)
