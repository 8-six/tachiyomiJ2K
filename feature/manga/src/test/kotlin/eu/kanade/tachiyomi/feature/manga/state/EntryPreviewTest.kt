package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntryPreviewTest {
    private val key = WorkKey(sourceId = 1L, path = "/blue")

    @Test
    fun `the first frame has the cover and title the opening screen showed`() {
        val state = openingState(key, EntryPreview(title = "Blue Period", coverUrl = "cover://blue", isFavorite = true))

        assertTrue(state.isLoading)
        assertTrue(state.isFavorite)
        assertEquals("Blue Period", state.title)
        assertEquals("cover://blue", state.header.cover?.model)
    }

    @Test
    fun `a custom cover is the one shown`() {
        val preview = EntryPreview(title = "Blue Period", coverUrl = "cover://blue", customCoverRevision = 3L)

        assertEquals(CustomCover(key = key, revision = 3L), openingState(key, preview).header.cover?.model)
    }

    @Test
    fun `without a preview only the source's kind is known`() {
        assertNull(openingState(key, null).header.cover)
        assertFalse(openingState(key, null).header.isLocal)
        assertTrue(openingState(WorkKey(sourceId = 0L, path = "/a"), null).header.isLocal)
    }
}
