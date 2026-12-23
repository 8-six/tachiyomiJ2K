package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** The rows search looks through, held as one stable value. */
@Immutable
data class SettingsSearchEntries(
    val entries: List<SettingsSearchEntry> = emptyList(),
)
