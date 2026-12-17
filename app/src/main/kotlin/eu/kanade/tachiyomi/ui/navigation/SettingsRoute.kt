package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import kotlinx.serialization.Serializable

@Serializable
data class SettingsRoute(
    val section: SettingsSection = SettingsSection.MAIN,
    /** The key of the row a settings search opened, which the section scrolls to and flashes. */
    val highlightKey: String? = null,
) : NavKey
