package eu.kanade.tachiyomi.domain.chapter

import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ScanlatorSettingsTest {
    private val all = setOf("Alpha", "Beta", "Gamma")

    @Test
    fun `stored values round trip in J2K form`() {
        val settings = ScanlatorSettings.fromStored(hidden = "Beta & Alpha", priority = "Gamma & Beta", mergeMode = 1)

        assertEquals(setOf("Alpha", "Beta"), settings.hidden)
        assertEquals(listOf("Gamma", "Beta"), settings.priority)
        assertEquals(SmartMergeMode.ENABLED, settings.mergeMode)
        assertEquals("Alpha & Beta", settings.storedHidden)
        assertEquals("Gamma & Beta", settings.storedPriority)
        assertEquals(1, settings.storedMergeMode)
        assertNull(ScanlatorSettings().storedHidden)
        assertNull(ScanlatorSettings().storedPriority)
        assertEquals(ScanlatorSettings(), ScanlatorSettings.fromStored(hidden = null, priority = "", mergeMode = 7))
    }

    @Test
    fun `an edit keeps one group shown and leaves an untouched order alone`() {
        val current = ScanlatorSettings(priority = listOf("Beta"))

        assertEquals(
            ScanlatorSettings(hidden = setOf("Alpha"), priority = listOf("Beta"), mergeMode = SmartMergeMode.DISABLED),
            current
                .edited(ScanlatorEdit(SmartMergeMode.DISABLED, priority = null, hidden = setOf("Alpha", "Gone")), all),
        )
        assertEquals(
            ScanlatorSettings(),
            current.edited(ScanlatorEdit(SmartMergeMode.FOLLOW_GLOBAL, priority = emptyList(), hidden = all), all),
        )
        val edit =
            ScanlatorEdit(
                mergeMode = SmartMergeMode.ENABLED,
                priority = listOf("Gamma", "Alpha", "Beta"),
                hidden = emptySet(),
            )
        val reordered = current.edited(edit = edit, all = all)

        assertEquals(listOf("Gamma", "Alpha", "Beta"), reordered.priority)
    }
}
