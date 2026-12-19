package eu.kanade.tachiyomi.ui.main.components

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NavLabelsTest {
    @Test
    fun `always shows every label`() {
        assertTrue(showsNavLabel(navLabels = 0, isSelected = false))
        assertTrue(showsNavLabel(navLabels = 0, isSelected = true))
    }

    @Test
    fun `selected only shows the label of the selected item`() {
        assertTrue(showsNavLabel(navLabels = 1, isSelected = true))
        assertFalse(showsNavLabel(navLabels = 1, isSelected = false))
    }

    @Test
    fun `never hides every label`() {
        assertFalse(showsNavLabel(navLabels = 2, isSelected = true))
        assertFalse(showsNavLabel(navLabels = 2, isSelected = false))
    }
}
