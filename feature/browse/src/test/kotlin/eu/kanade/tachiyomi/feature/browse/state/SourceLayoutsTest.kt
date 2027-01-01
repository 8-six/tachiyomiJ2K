package eu.kanade.tachiyomi.feature.browse.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SourceLayoutsTest {
    @Test
    fun `layouts survive a round trip and broken lines are skipped`() {
        val layouts = mapOf(4L to SourceLayout.LIST, -9L to SourceLayout.COMPACT)

        assertEquals(layouts, decodeSourceLayouts(encodeSourceLayouts(layouts)))
        assertEquals(
            emptyMap<Long, SourceLayout>(),
            decodeSourceLayouts(listOf("junk", "x\t1", "4\ty", "").joinToString("\n")),
        )
    }

    @Test
    fun `the library's row of covers shows as a comfortable grid`() {
        val row = 4

        assertEquals(SourceLayout.COMFORTABLE, SourceLayout.fromStored(row))
    }

    @Test
    fun `a compact source has no titles where the library has none`() {
        assertEquals(SourceLayout.COVER_ONLY, SourceLayout.COVER_ONLY.orOwn(SourceLayout.COMPACT))
        assertEquals(SourceLayout.LIST, SourceLayout.COVER_ONLY.orOwn(SourceLayout.LIST))
        assertEquals(SourceLayout.COMPACT, SourceLayout.COMFORTABLE.orOwn(SourceLayout.COMPACT))
    }
}
