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

// J2K's main page groups, in J2K's order.
val SETTINGS_SECTION_GROUPS: List<List<SettingsSectionEntry>> =
    listOf(
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.GENERAL,
                iconRes = R.drawable.ic_tune_24dp,
                titleRes = R.string.settings_general,
                summaryRes = R.string.settings_general_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.APPEARANCE,
                iconRes = R.drawable.ic_appearance_outline_24dp,
                titleRes = R.string.settings_appearance,
                summaryRes = R.string.settings_appearance_summary,
            ),
        ),
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.LIBRARY,
                iconRes = R.drawable.ic_library_outline_24dp,
                titleRes = R.string.library,
                summaryRes = R.string.settings_library_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.READER,
                iconRes = R.drawable.ic_read_outline_24dp,
                titleRes = R.string.reader,
                summaryRes = R.string.settings_reader_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.DOWNLOADS,
                iconRes = R.drawable.ic_download_24dp,
                titleRes = R.string.downloads,
                summaryRes = R.string.settings_downloads_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.BROWSE,
                iconRes = R.drawable.ic_browse_outline_24dp,
                titleRes = R.string.browse,
                summaryRes = R.string.settings_browse_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.TRACKING,
                iconRes = R.drawable.ic_sync_24dp,
                titleRes = R.string.settings_tracking,
                summaryRes = R.string.settings_tracking_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.BACKUP,
                iconRes = R.drawable.ic_backup_restore_24dp,
                titleRes = R.string.backup_and_restore,
                summaryRes = R.string.settings_backup_summary,
            ),
        ),
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.SECURITY,
                iconRes = R.drawable.ic_security_24dp,
                titleRes = R.string.settings_security,
                summaryRes = R.string.settings_security_summary,
            ),
            SettingsSectionEntry(
                section = SettingsSection.ADVANCED,
                iconRes = R.drawable.ic_code_24dp,
                titleRes = R.string.settings_advanced,
                summaryRes = R.string.settings_advanced_summary,
            ),
        ),
        listOf(
            SettingsSectionEntry(
                section = SettingsSection.ABOUT,
                iconRes = R.drawable.ic_info_outline_24dp,
                titleRes = R.string.settings_about,
                summaryRes = R.string.settings_about_summary,
            ),
        ),
    )
