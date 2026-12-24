package eu.kanade.tachiyomi.data.source

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.ui.importlegacy.FakePreferenceStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SavedSourceNamesTest {
    private val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    @Test
    fun `a remembered name outlives the source and wins over the repository's`() {
        SavedSourceNames(preferences) { emptyMap() }.remember(mapOf(7L to "Comick: EN", 8L to "  "))

        val names = SavedSourceNames(preferences) { mapOf(7L to "Other", 9L to "Listed") }

        assertEquals("Comick: EN", names.name(7L))
        assertEquals("Listed", names.name(9L))
        assertNull(names.name(8L))
    }
}
