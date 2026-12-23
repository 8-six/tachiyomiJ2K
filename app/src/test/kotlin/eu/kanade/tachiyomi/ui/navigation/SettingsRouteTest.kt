package eu.kanade.tachiyomi.ui.navigation

import android.os.Bundle
import androidx.savedstate.savedState
import androidx.savedstate.serialization.decodeFromSavedState
import androidx.savedstate.serialization.encodeToSavedState
import eu.kanade.tachiyomi.feature.settings.SettingsSection
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsRouteTest {
    @Test
    fun `every section survives a saved state`() {
        val routes = SettingsSection.entries.map { section -> SettingsRoute(section = section, highlightKey = "row") }

        assertEquals(routes, routes.map { route -> restore(encodeToSavedState(SettingsRoute.serializer(), route)) })
    }

    @Test
    fun `a removed section opens the main settings page`() {
        val removed = listOf("GENERAL", "BROWSE", "DOWNLOADS")

        assertEquals(
            removed.map { SettingsRoute() },
            removed.map { name -> restore(savedState { putString(key = "section_name", value = name) }) },
        )
    }

    @Test
    fun `a section saved by its old position opens the main settings page`() {
        // The enum had 12 sections and was saved as its ordinal, so the last two no longer exist.
        val positions = 0..11

        assertEquals(
            positions.map { SettingsRoute() },
            positions.map { position -> restore(savedState { putInt("section", position) }) },
        )
    }

    private fun restore(state: Bundle): SettingsRoute = decodeFromSavedState(SettingsRoute.serializer(), state)
}
