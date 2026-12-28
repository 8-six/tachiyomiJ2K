package eu.kanade.tachiyomi.feature.settings.state

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.SettingsSection

@Immutable
data class SettingsSectionEntry(
    val section: SettingsSection,
    @DrawableRes val iconRes: Int,
    @StringRes val titleRes: Int,
    @StringRes val summaryRes: Int,
)

// The main page groups: how the app looks and reads, where works come from, the data it keeps, and the app itself.
val SETTINGS_SECTION_GROUPS: List<List<SettingsSectionEntry>> =
    listOf(
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.APPEARANCE,
                iconRes = R.drawable.ic_appearance_outline_24dp,
                titleRes = R.string.settings_appearance,
                summaryRes = R.string.settings_appearance_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.LIBRARY,
                iconRes = R.drawable.ic_library_outline_24dp,
                titleRes = R.string.library,
                summaryRes = R.string.settings_library_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.RECENTS,
                iconRes = R.drawable.ic_recents_outline_24dp,
                titleRes = R.string.recents,
                summaryRes = R.string.settings_recents_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.READER,
                iconRes = R.drawable.ic_read_outline_24dp,
                titleRes = R.string.settings_reading,
                summaryRes = R.string.settings_reading_summary,
            ),
        ),
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.SOURCES,
                iconRes = R.drawable.ic_browse_outline_24dp,
                titleRes = R.string.settings_sources,
                summaryRes = R.string.settings_sources_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.DOWNLOADS,
                iconRes = R.drawable.ic_download_24dp,
                titleRes = R.string.downloads,
                summaryRes = R.string.settings_downloads_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.TRACKING,
                iconRes = R.drawable.ic_sync_24dp,
                titleRes = R.string.settings_tracking,
                summaryRes = R.string.settings_tracking_summary,
            ),
        ),
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.BACKUP,
                iconRes = R.drawable.ic_backup_restore_24dp,
                titleRes = R.string.settings_backup,
                summaryRes = R.string.settings_backup_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.STORAGE,
                iconRes = R.drawable.ic_storage_24dp,
                titleRes = R.string.storage,
                summaryRes = R.string.settings_storage_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.SECURITY,
                iconRes = R.drawable.ic_security_24dp,
                titleRes = R.string.settings_security,
                summaryRes = R.string.settings_security_summary,
            ),
        ),
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.ADVANCED,
                iconRes = R.drawable.ic_code_24dp,
                titleRes = R.string.settings_advanced,
                summaryRes = R.string.settings_advanced_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.ABOUT,
                iconRes = R.drawable.ic_info_outline_24dp,
                titleRes = R.string.settings_about,
                summaryRes = R.string.settings_about_summary,
            ),
        ),
    )
