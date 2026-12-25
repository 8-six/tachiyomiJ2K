package eu.kanade.tachiyomi.ui.importlegacy

import eu.kanade.tachiyomi.core.backup.BackupPreferenceValue
import eu.kanade.tachiyomi.core.backup.CategoryPreferences
import eu.kanade.tachiyomi.core.backup.InMemoryBackupPreferenceStore
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportResult
import eu.kanade.tachiyomi.data.legacy.LegacyImportWithSettings
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LegacyImportWithSettingsTest {
    private val library = FakeLegacyImport()

    @Test
    fun `the first import points the settings at the new numbers and a later one leaves them`() =
        runTest {
            val settings = InMemoryBackupPreferenceStore(mapOf(KEY to stored("7")))
            val legacyImport =
                LegacyImportWithSettings(
                    library = library,
                    settings = CategoryPreferences(settings),
                    ioDispatcher = UnconfinedTestDispatcher(testScheduler),
                )

            library.importResult = LegacyImportResult.Imported(legacyImportReport().copy(categoryIds = mapOf(7L to 2L)))

            assertEquals(library.importResult, legacyImport.importLibrary())
            assertEquals(stored("2"), settings.getAll()[KEY])

            library.importResult = LegacyImportResult.Imported(legacyImportReport())

            assertEquals(library.importResult, legacyImport.importLibrary())
            assertEquals(stored("2"), settings.getAll()[KEY])
        }

    private fun stored(id: String) = BackupPreferenceValue.StringSetValue(setOf(id))

    private companion object {
        const val KEY = "library_update_categories"
    }
}
