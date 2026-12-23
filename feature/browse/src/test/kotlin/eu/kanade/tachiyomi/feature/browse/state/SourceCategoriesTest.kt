package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class SourceCategoriesTest {
    private val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
    private val categories = SourceCategories(preferences)

    @Test
    fun `the categories are stored as J2K's JSON map`() {
        categories.save(mapOf("Fast" to setOf(1L, 2L)))

        assertEquals("""{"Fast":[1,2]}""", preferences.sourceCategories().get())
        assertEquals(mapOf("Fast" to setOf(1L, 2L)), categories.all())
    }

    @Test
    fun `an unreadable value is no categories`() {
        for (stored in listOf("", "[]", """{"Fast":""", """{"Fast":["x"]}""")) {
            preferences.sourceCategories().set(stored)

            assertEquals(emptyMap<String, Set<Long>>(), categories.all())
        }
    }

    @Test
    fun `removing a category frees the lists limited to it and keeps the others`() {
        categories.save(mapOf("Fast" to setOf(1L), "Slow" to setOf(2L)))
        preferences.globalSearchSourceCategory().set("Fast")
        preferences.browseSourceCategory().set("Slow")

        categories.save(mapOf("Slow" to setOf(2L)))

        assertEquals("", preferences.globalSearchSourceCategory().get())
        assertEquals("Slow", preferences.browseSourceCategory().get())
    }

    @Test
    fun `an empty or unknown name limits nothing`() {
        val all = mapOf("Fast" to setOf(1L))

        assertNull(all.idsOf(""))
        assertNull(all.idsOf("Gone"))
        assertEquals(setOf(1L), all.idsOf("Fast"))
    }
}
