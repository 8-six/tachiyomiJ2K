package eu.kanade.tachiyomi.feature.settings.state

import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SettingsSectionEntryTest {
    @Test
    fun `main page groups the sections by what belongs together`() {
        val groups = SETTINGS_SECTION_GROUPS.map { group -> group.map(SettingsSectionEntry::section) }

        assertEquals(
            listOf(
                listOf(
                    SettingsSection.APPEARANCE,
                    SettingsSection.LIBRARY,
                    SettingsSection.RECENTS,
                    SettingsSection.READER,
                ),
                listOf(SettingsSection.SOURCES, SettingsSection.DOWNLOADS, SettingsSection.TRACKING),
                listOf(SettingsSection.BACKUP, SettingsSection.STORAGE, SettingsSection.SECURITY),
                listOf(SettingsSection.ADVANCED, SettingsSection.ABOUT),
            ),
            groups,
        )
    }
}
