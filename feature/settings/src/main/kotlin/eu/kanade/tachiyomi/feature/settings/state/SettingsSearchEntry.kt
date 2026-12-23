package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/**
 * A search hit with its texts in the current language. [key] is null for a whole section, and [value] is what the row
 * shows as its value, blank when it has none.
 */
@Immutable
data class SettingsSearchEntry(
    val section: SettingsSection,
    val key: String?,
    val title: String,
    val summary: String,
    val breadcrumb: String,
    val value: String = "",
)
