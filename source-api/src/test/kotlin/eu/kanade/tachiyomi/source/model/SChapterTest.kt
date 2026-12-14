@file:Suppress("DEPRECATION") // Tests cover legacy chapter fields kept for the extension ABI.

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import kotlin.time.Instant

class SChapterTest {
    @Test
    fun `create returns a chapter with default metadata`() {
        val chapter = SChapter.create()

        assertEquals("", chapter.url)
        assertEquals("", chapter.name)
        assertNull(chapter.thumbnail)
        assertNull(chapter.volume)
        assertEquals(-1f, chapter.chapter_number)
        assertNull(chapter.number)
        assertNull(chapter.scanlator)
        assertEquals(emptyList<String>(), chapter.scanlators)
        assertEquals(0L, chapter.date_upload)
        assertNull(chapter.language)
        assertEquals(SChapter.ContentAccess.Open, chapter.contentAccess)
        assertNull(chapter.note)
        assertEquals(SChapter.Stats(), chapter.stats)
        assertFalse(chapter.hasMusic)
        assertTrue(chapter.memo.isEmpty())
    }

    @Test
    fun `thumbnail defaults its aspect ratio to one`() {
        val thumbnail = SChapter.Thumbnail("https://example.org/chapter.jpg")

        assertEquals("https://example.org/chapter.jpg", thumbnail.url)
        assertEquals(1.0, thumbnail.aspectRatio)
        assertEquals(1.5, SChapter.Thumbnail("url", 1.5).aspectRatio)
    }

    @Test
    fun `stats and scheduled access keep their values`() {
        val stats = SChapter.Stats(views = 10, likes = 2)
        val unlockAt = Instant.fromEpochMilliseconds(1234)
        val access = SChapter.ContentAccess.Scheduled(unlockAt)

        assertEquals(10L, stats.views)
        assertEquals(2L, stats.likes)
        assertEquals(unlockAt, access.unlockAt)
    }

    @Test
    fun `copyFrom copies every field including the new metadata`() {
        val memo = buildJsonObject { put(key = "key", value = "value") }
        val source =
            SChapter.create().apply {
                url = "/chapter/1"
                name = "Chapter 1"
                thumbnail = SChapter.Thumbnail("https://example.org/1.jpg", 0.75)
                volume = "1"
                chapter_number = 1.5f
                number = "1.5"
                scanlator = "Group"
                scanlators = listOf("Group")
                date_upload = 100L
                language = "en"
                contentAccess = SChapter.ContentAccess.Locked
                note = "note"
                stats = SChapter.Stats(views = 5, likes = 1)
                hasMusic = true
                this.memo = memo
            }

        val target = SChapter.create()

        target.copyFrom(source)

        assertEquals(source.url, target.url)
        assertEquals(source.name, target.name)
        assertEquals(source.thumbnail?.url, target.thumbnail?.url)
        assertEquals(source.thumbnail?.aspectRatio, target.thumbnail?.aspectRatio)
        assertEquals(source.volume, target.volume)
        assertEquals(source.chapter_number, target.chapter_number)
        assertEquals(source.number, target.number)
        assertEquals(source.scanlator, target.scanlator)
        assertEquals(source.scanlators, target.scanlators)
        assertEquals(source.date_upload, target.date_upload)
        assertEquals(source.language, target.language)
        assertEquals(source.contentAccess, target.contentAccess)
        assertEquals(source.note, target.note)
        assertEquals(source.stats, target.stats)
        assertEquals(source.hasMusic, target.hasMusic)
        assertSame(memo, target.memo)
    }

    @Test
    fun `copy returns an independent chapter`() {
        val source =
            SChapter.create().apply {
                url = "/chapter/1"
                name = "Chapter 1"
                thumbnail = SChapter.Thumbnail("https://example.org/1.jpg")
                hasMusic = true
            }

        val copy = source.copy()

        assertEquals(source.url, copy.url)
        assertEquals(source.name, copy.name)
        assertEquals(source.thumbnail?.url, copy.thumbnail?.url)
        assertTrue(copy.hasMusic)
        assertFalse(source === copy)
    }
}
