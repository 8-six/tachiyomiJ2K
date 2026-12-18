package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SettingsSectionEntryTest {
    @Test
    fun `main page lists the sections in J2K's order and groups`() {
        val groups = SETTINGS_SECTION_GROUPS.map { group -> group.map(SettingsSectionEntry::section) }

        assertEquals(
            listOf(
                listOf(SettingsSection.GENERAL, SettingsSection.APPEARANCE),
                listOf(
                    SettingsSection.LIBRARY,
                    SettingsSection.READER,
                    SettingsSection.DOWNLOADS,
                    SettingsSection.BROWSE,
                    SettingsSection.TRACKING,
                ),
                listOf(SettingsSection.BACKUP, SettingsSection.SECURITY, SettingsSection.ADVANCED),
                listOf(SettingsSection.ABOUT),
            ),
            groups,
        )
    }
}
