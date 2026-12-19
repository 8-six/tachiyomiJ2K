package eu.kanade.tachiyomi.domain.browse

import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SourceContentTypeTest {
    @Test
    fun `preference values map to types and unknown values to all`() {
        assertEquals(SourceContentType.ALL, SourceContentType.fromPreference(-1))
        assertEquals(SourceContentType.MANGA, SourceContentType.fromPreference(0))
        assertEquals(SourceContentType.NOVEL, SourceContentType.fromPreference(1))
        assertEquals(SourceContentType.ALL, SourceContentType.fromPreference(UNKNOWN))
    }

    @Test
    fun `each type matches its kind and all matches both`() {
        assertTrue(SourceContentType.ALL.matches(MediaKind.NOVEL))
        assertTrue(SourceContentType.MANGA.matches(MediaKind.MANGA))
        assertFalse(SourceContentType.MANGA.matches(MediaKind.NOVEL))
        assertTrue(SourceContentType.NOVEL.matches(MediaKind.NOVEL))
        assertFalse(SourceContentType.NOVEL.matches(MediaKind.MANGA))
    }

    @Test
    fun `sources sort reads unknown values as alphabetical`() {
        assertEquals(SourcesSort.ALPHA, SourcesSort.fromPreference(0))
        assertEquals(SourcesSort.ENABLED, SourcesSort.fromPreference(1))
        assertEquals(SourcesSort.ALPHA, SourcesSort.fromPreference(UNKNOWN))
    }

    private companion object {
        const val UNKNOWN = 7
    }
}
