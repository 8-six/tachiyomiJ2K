package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** What the rows show right now, by [SettingsItem.key]: the value of each, and the titles that depend on the state. */
@Immutable
data class SettingsLiveTexts(
    val values: Map<String, String> = emptyMap(),
    val titles: Map<String, String> = emptyMap(),
)
