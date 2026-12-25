package eu.kanade.tachiyomi.domain.browse.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SafTreeLabelTest {
    @Test
    fun `primary volume ids give the internal path`() {
        val label = checkNotNull(SafTreeLabel.parse("primary:Manga/Ongoing"))

        assertEquals(SafTreeLabel(volumeId = "primary", path = "Manga/Ongoing"), label)
        assertTrue(label.isPrimary)
    }

    @Test
    fun `removable volume ids keep the volume id`() {
        val label = checkNotNull(SafTreeLabel.parse("1A2B-3C4D:Books"))

        assertEquals(SafTreeLabel(volumeId = "1A2B-3C4D", path = "Books"), label)
        assertFalse(label.isPrimary)
    }

    @Test
    fun `the volume root has an empty path and slashes are trimmed`() {
        assertEquals(SafTreeLabel(volumeId = "primary", path = ""), SafTreeLabel.parse("primary:"))
        assertEquals(SafTreeLabel(volumeId = "primary", path = "Manga"), SafTreeLabel.parse("primary:/Manga/"))
    }

    @Test
    fun `only the first colon separates the volume`() {
        assertEquals(SafTreeLabel(volumeId = "primary", path = "a:b"), SafTreeLabel.parse("primary:a:b"))
    }

    @Test
    fun `the name shows the volume only when it is a removable one`() {
        assertEquals("Manga/Ongoing", SafTreeLabel.parse("primary:Manga/Ongoing")?.displayName)
        assertEquals("1A2B-3C4D/Books", SafTreeLabel.parse("1A2B-3C4D:Books")?.displayName)
    }

    @Test
    fun `malformed ids give null`() {
        assertNull(SafTreeLabel.parse(""))
        assertNull(SafTreeLabel.parse("Manga/Ongoing"))
        assertNull(SafTreeLabel.parse(":Manga"))
        assertNull(SafTreeLabel.parse(" :Manga"))
        assertNull(SafTreeLabel.parse("a/b:Manga"))
    }
}
