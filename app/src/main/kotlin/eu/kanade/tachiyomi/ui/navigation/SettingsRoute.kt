package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import kotlinx.serialization.Serializable

@Serializable
data class SettingsRoute(
    val section: SettingsSection = SettingsSection.MAIN,
) : NavKey
