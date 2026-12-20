package eu.kanade.tachiyomi.feature.settings.state

import android.content.Context
import android.os.Looper
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class SettingsMigrationViewModelTest {
    private lateinit var preferences: Preferences

    @Before
    fun setUp() {
        val context = RuntimeEnvironment.getApplication()
        val shared = context.getSharedPreferences("settings-migration-${System.nanoTime()}", Context.MODE_PRIVATE)

        preferences = Preferences(AndroidPreferenceStore(shared), PreferenceDefaults())
    }

    @Test
    fun `skip pre-migration is bound to j2k's key and shows once sources were saved`() {
        val viewModel = viewModel()

        assertEquals(preferences.skipPreMigration().key(), SettingsBrowseItems.skipPreMigration.key)
        assertFalse(viewModel.state.value.browse.isSkipPreMigrationVisible)

        viewModel.onEvent(SettingsEvent.BrowseToggleChanged(SettingsBrowseToggle.SKIP_PRE_MIGRATION, true))

        assertTrue(preferences.skipPreMigration().get())
        assertTrue(viewModel.state.value.browse.isSkipPreMigrationVisible)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.skipPreMigration.key))

        assertFalse(preferences.skipPreMigration().get())
        assertFalse(viewModel.state.value.browse.isSkipPreMigrationVisible)
        assertTrue(SettingsBrowseItems.skipPreMigration.key !in SettingsItems.actionKeys)
    }

    @Test
    fun `a saved migration source list keeps skip pre-migration visible after restoring it`() {
        preferences.migrationSources().set("1")
        val viewModel = viewModel()

        assertTrue(viewModel.state.value.browse.isSkipPreMigrationVisible)

        viewModel.onEvent(SettingsEvent.RestoreDefault(SettingsBrowseItems.skipPreMigration.key))

        assertFalse(preferences.skipPreMigration().get())
        assertTrue(viewModel.state.value.browse.isSkipPreMigrationVisible)
    }

    @Test
    fun `match pinned sources stores the pinned list and undo puts the previous list back`() {
        preferences.migrationSources().set("9")
        preferences.pinnedCatalogues().set(setOf("1", "3"))
        val viewModel = viewModel()

        viewModel.onEvent(SettingsEvent.MatchPinnedSourcesRequested)

        assertEquals(
            setOf("1", "3"),
            preferences
                .migrationSources()
                .get()
                .split("/")
                .toSet(),
        )

        val undo = viewModel.state.value.browse.migrationSourcesUndo

        assertEquals("9", undo?.previous)
        assertEquals(1L, undo?.id)

        shadowOf(Looper.getMainLooper()).idle()
        assertEquals(undo, viewModel.state.value.browse.migrationSourcesUndo)

        viewModel.onEvent(SettingsEvent.MigrationSourcesUndo(undo!!.id, undo.previous))

        assertEquals("9", preferences.migrationSources().get())
        assertNull(viewModel.state.value.browse.migrationSourcesUndo)
    }

    @Test
    fun `match enabled sources filters enabled languages and hidden sources then sorts by j2k's label`() {
        preferences.enabledLanguages().set(setOf("en", "es"))
        preferences.hiddenSources().set(setOf("3"))
        val viewModel =
            viewModel(
                sources =
                    listOf(
                        SettingsCatalogueSource(id = 1L, name = "Zeta", language = "en"),
                        SettingsCatalogueSource(id = 2L, name = "Alpha", language = "en"),
                        SettingsCatalogueSource(id = 3L, name = "Hidden", language = "en"),
                        SettingsCatalogueSource(id = 4L, name = "Beta", language = "es"),
                        SettingsCatalogueSource(id = 5L, name = "Other", language = "ja"),
                    ),
            )

        viewModel.onEvent(SettingsEvent.MatchEnabledSourcesRequested)

        assertEquals("2/1/4", preferences.migrationSources().get())

        val undo = viewModel.state.value.browse.migrationSourcesUndo

        assertEquals("", undo?.previous)
        assertTrue(viewModel.state.value.browse.isSkipPreMigrationVisible)

        viewModel.onEvent(SettingsEvent.MigrationSourcesNoticeDismissed(undo!!.id))

        assertNull(viewModel.state.value.browse.migrationSourcesUndo)
        assertEquals("2/1/4", preferences.migrationSources().get())
    }

    private fun viewModel(sources: List<SettingsCatalogueSource> = emptyList()) =
        SettingsViewModel(
            preferences = preferences,
            shizuku = ShizukuInstallCheck { true },
            catalogueSources = SettingsCatalogueSources { sources },
        )
}
