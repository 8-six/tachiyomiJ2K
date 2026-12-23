package eu.kanade.tachiyomi.ui.navigation

import androidx.navigation3.runtime.NavKey
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SettingsRoute(
    // States saved before the sections were regrouped hold an ordinal under "section", which now means another page.
    @SerialName("section_name")
    @Serializable(with = SettingsSectionSerializer::class)
    val section: SettingsSection = SettingsSection.MAIN,
    /** The key of the row a settings search opened, which the section scrolls to and flashes. */
    val highlightKey: String? = null,
) : NavKey
