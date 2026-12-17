package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.settings.SettingsSection

/**
 * One row of a settings page. [key] is the preference the row edits; the restore button and search highlight use it.
 * [categoryRes] names the group the row sits under, which search shows as a breadcrumb.
 */
@Immutable
data class SettingsItem(
    val key: String,
    val section: SettingsSection,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int? = null,
    @StringRes val categoryRes: Int? = null,
)
