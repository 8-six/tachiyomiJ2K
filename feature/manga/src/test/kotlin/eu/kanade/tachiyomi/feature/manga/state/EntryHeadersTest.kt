package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.WorkCustomInfo
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.cover.CustomCover
import eu.kanade.tachiyomi.core.ui.cover.SourceCover
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EntryHeadersTest {
    private val key = WorkKey(sourceId = 7L, path = "/w")
    private val metadata =
        WorkMetadata(
            author = " Ishida Sui ",
            artist = "Ishida Sui",
            description = "<p>Ghouls</p>",
            genres = listOf("Action", " Horror ", "", "Action"),
            status = 2,
            thumbnailUrl = "https://example.org/c.jpg",
        )
    private val inputs =
        HeaderInputs(
            custom = null,
            coverRevision = null,
            sourceName = "MangaDex",
            hasCategories = true,
            isCoverThemed = true,
            isShowingImages = false,
        )

    @Test
    fun `the source's values fill the header`() {
        val header = buildHeader(key = key, metadata = metadata, inputs = inputs)

        // The same person as author and artist is named once, as J2K's hasSameAuthorAndArtist does.
        assertEquals("Ishida Sui", header.author)
        assertEquals(PublicationStatus.COMPLETED, header.status)
        assertEquals("MangaDex", header.sourceName)
        assertEquals(listOf("Action", "Horror"), header.genres)
        assertEquals("Ghouls", header.description.text)
        assertEquals(SourceCover(sourceId = key.sourceId, url = "https://example.org/c.jpg"), header.cover?.model)
        assertFalse(header.isLocal)
        assertTrue(header.hasCategories)
        assertTrue(header.isCoverThemed)
    }

    @Test
    fun `the user's edits win over the source's values`() {
        val custom =
            WorkCustomInfo(
                author = "Author",
                artist = "Artist",
                description = "Mine",
                genres = emptyList(),
                status = 6,
                hasCover = true,
            )

        val header =
            buildHeader(key = key, metadata = metadata, inputs = inputs.copy(custom = custom, coverRevision = 12L))

        assertEquals("Author, Artist", header.author)
        assertEquals(PublicationStatus.ON_HIATUS, header.status)
        assertEquals(emptyList<String>(), header.genres)
        assertEquals("Mine", header.description.text)
        assertEquals(CustomCover(key = key, revision = 12L), header.cover?.model)
    }

    @Test
    fun `a local work with no names or status keeps them out`() {
        val local = WorkKey(sourceId = 0L, path = "/folder")

        val header =
            buildHeader(
                key = local,
                metadata = WorkMetadata(author = "  ", status = 42),
                inputs = inputs.copy(sourceName = null),
            )

        assertNull(header.author)
        assertEquals(PublicationStatus.UNKNOWN, header.status)
        assertNull(header.sourceName)
        assertNull(header.cover?.model)
        assertTrue(header.isLocal)
    }
}
