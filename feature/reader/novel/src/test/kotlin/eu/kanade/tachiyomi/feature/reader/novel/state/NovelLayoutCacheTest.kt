package eu.kanade.tachiyomi.feature.reader.novel.state

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.sp
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class NovelLayoutCacheTest {
    private fun cache(
        maxEntries: Int = 3,
        maxWeight: Long = 100,
    ) = NovelLayoutCache<String, String>(
        maxEntries = maxEntries,
        maxWeight = maxWeight,
        weightOf = { key -> key.length.toLong() },
    )

    @Test
    fun `a hit returns the stored layout without measuring again`() {
        val layouts = cache()
        var measured = 0

        repeat(times = 3) { layouts.getOrPut("chapter") { "layout ${++measured}" } }

        assertEquals("layout 1", layouts.getOrPut("chapter") { "again" })
        assertEquals(1, measured)
    }

    @Test
    fun `the least recently used entry goes first once the count is full`() {
        val layouts = cache(maxEntries = 2)

        layouts.put(key = "a", value = "1")
        layouts.put(key = "b", value = "2")
        layouts.getOrPut("a") { "unused" }
        layouts.put(key = "c", value = "3")

        assertTrue("a" in layouts)
        assertFalse("b" in layouts)
        assertTrue("c" in layouts)
        assertEquals(2, layouts.size)
    }

    @Test
    fun `the weight bound evicts old entries but keeps the newest even when it alone is too heavy`() {
        val layouts = cache(maxEntries = 10, maxWeight = 10)

        layouts.put(key = "aaaa", value = "1")
        layouts.put(key = "bbbb", value = "2")
        layouts.put(key = "cccc", value = "3")

        assertFalse("aaaa" in layouts)
        assertEquals(8L, layouts.weight)

        layouts.put(key = "x".repeat(50), value = "big")

        assertEquals(1, layouts.size)
        assertEquals(50L, layouts.weight)

        layouts.clear()

        assertEquals(0L, layouts.weight)
    }

    @Test
    fun `replacing a key keeps its weight counted once`() {
        val layouts = cache()

        layouts.put(key = "abc", value = "1")
        layouts.put(key = "abc", value = "2")

        assertEquals(3L, layouts.weight)
        assertEquals("2", layouts.getOrPut("abc") { "unused" })
    }

    @Test
    fun `keys differ by text, width and measured style but not by color`() {
        val style = TextStyle(fontSize = 18.sp)
        val key =
            NovelLayoutKey(
                chapterPath = "/c1",
                textLength = 5,
                textHash = "Hello".hashCode(),
                width = 400,
                style = style,
                density = 2f,
                fontScale = 1f,
                isBionic = false,
                paragraphSpacingTenths = 8,
            )

        assertEquals(key, key.copy(style = style.copy(color = Color.Unspecified)))
        assertNotEquals(key, key.copy(textHash = "Hellp".hashCode()))
        assertNotEquals(key, key.copy(width = 401))
        assertNotEquals(key, key.copy(style = style.copy(fontSize = 19.sp)))
        assertNotEquals(key, key.copy(fontScale = 1.3f))
        assertNotEquals(key, key.copy(paragraphSpacingTenths = 0))
    }
}
