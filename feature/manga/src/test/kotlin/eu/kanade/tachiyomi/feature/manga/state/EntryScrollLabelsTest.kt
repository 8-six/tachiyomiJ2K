package eu.kanade.tachiyomi.feature.manga.state

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class EntryScrollLabelsTest {
    @Test
    fun `labels are built once, and only when read`() {
        var builds = 0
        val labels =
            EntryScrollLabels {
                builds++
                listOf(EntryScrollBubble.Top)
            }

        assertEquals(0, builds)
        labels.items
        labels.items
        assertEquals(1, builds)
    }
}
