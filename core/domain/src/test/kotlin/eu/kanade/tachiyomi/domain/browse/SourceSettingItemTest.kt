package eu.kanade.tachiyomi.domain.browse

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourceSettingItemTest {
    @Test
    fun `items are enabled and visible without summary by default`() {
        val items: List<SourceSettingItem> =
            listOf(
                SourceSettingItem.Text(key = "text", title = "Text"),
                SourceSettingItem.Switch(key = "switch", title = "Switch", isChecked = true),
                SourceSettingItem.Checkbox(key = "checkbox", title = "Checkbox", isChecked = false),
                SourceSettingItem.Select(key = "select", title = "Select", options = OPTIONS, value = "b"),
                SourceSettingItem.MultiSelect(key = "multi", title = "Multi", options = OPTIONS, values = setOf("a")),
                SourceSettingItem.EditText(key = "edit", title = "Edit", text = "x"),
            )

        assertEquals(listOf("text", "switch", "checkbox", "select", "multi", "edit"), items.map { it.key })
        assertTrue(items.all { it.isEnabled && it.isVisible && it.summary == null })
    }

    @Test
    fun `a select may hold no value`() {
        val select = SourceSettingItem.Select(key = "select", title = "Select", options = OPTIONS, value = null)

        assertNull(select.value)
    }

    private companion object {
        val OPTIONS =
            listOf(SourceSettingOption(label = "A", value = "a"), SourceSettingOption(label = "B", value = "b"))
    }
}
