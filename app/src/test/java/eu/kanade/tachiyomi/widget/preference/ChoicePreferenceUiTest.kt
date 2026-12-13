package eu.kanade.tachiyomi.widget.preference

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChoicePreferenceUiTest {
    @Test
    fun `two or three short options are segmented`() {
        assertTrue(ChoicePreferenceUi.isSegmentable(listOf("Top", "Center", "Bottom")))
        assertTrue(ChoicePreferenceUi.isSegmentable(listOf("Slim", "Detailed")))
    }

    @Test
    fun `one option or more than three use the sheet`() {
        assertFalse(ChoicePreferenceUi.isSegmentable(listOf("Only")))
        assertFalse(ChoicePreferenceUi.isSegmentable(listOf("A", "B", "C", "D")))
    }

    @Test
    fun `long labels use the sheet`() {
        assertFalse(ChoicePreferenceUi.isSegmentable(listOf("Paged (left to right)", "Long strip")))
        assertFalse(ChoicePreferenceUi.isSegmentable(listOf("Follow system", "Always light", "Always dark")))
    }
}
