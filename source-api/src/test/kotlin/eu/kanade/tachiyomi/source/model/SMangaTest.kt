@file:Suppress("DEPRECATION") // Tests cover legacy manga fields kept for the extension ABI.

package eu.kanade.tachiyomi.source.model

import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SMangaTest {
    @Test
    fun `create returns a manga with default metadata`() {
        val manga = SManga.create()

        assertEquals("", manga.url)
        assertEquals("", manga.title)
        assertEquals(emptyList<String>(), manga.altTitles)
        assertNull(manga.thumbnail_url)
        assertNull(manga.banner)
        assertEquals(SManga.UNKNOWN, manga.status)
        assertNull(manga.language)
        assertNull(manga.originalLanguage)
        assertNull(manga.contentRating)
        assertNull(manga.rating)
        assertNull(manga.description)
        assertNull(manga.genre)
        assertEquals(emptyList<String>(), manga.genres)
        assertEquals(emptyList<SManga.ExternalLink>(), manga.externalLinks)
        assertEquals(emptyList<SManga.ExtraInfo>(), manga.extraInfo)
        assertEquals(emptyMap<SManga.Tracker, String>(), manga.trackers)
        assertEquals(SManga.Stats(), manga.stats)
        assertNull(manga.readingMode)
        assertEquals(UpdateStrategy.ALWAYS_UPDATE, manga.update_strategy)
        assertTrue(manga.memo.isEmpty())
        assertFalse(manga.initialized)
    }

    @Test
    fun `new status constants keep their binary values`() {
        assertEquals(5, SManga.CANCELLED)
        assertEquals(6, SManga.ON_HIATUS)
        assertEquals(7, SManga.DROPPED)
        assertEquals(8, SManga.UPCOMING)
    }

    @Test
    fun `copy duplicates every metadata field`() {
        val memo = buildJsonObject { put(key = "key", value = "value") }
        val manga =
            SManga.create().apply {
                url = "/manga/one"
                title = "One"
                altTitles = listOf("Uno")
                thumbnail_url = "https://example.org/cover.jpg"
                banner = "https://example.org/banner.jpg"
                artist = "Artist"
                author = "Author"
                status = SManga.ONGOING
                language = "en"
                originalLanguage = "ja"
                contentRating = SManga.ContentRating.Teen
                rating = SManga.Rating(score = 87, votes = 12)
                description = "Description"
                genre = "Action"
                genres = listOf("Action", "Drama")
                externalLinks =
                    listOf(SManga.ExternalLink(label = "Site", url = "https://example.org", language = "en"))
                extraInfo = listOf(SManga.ExtraInfo(label = "Label", value = "Value"))
                trackers = mapOf(SManga.Tracker.AniList to "123")
                stats = SManga.Stats(views = 10, likes = 2, followers = 3)
                readingMode = SManga.ReadingMode.LongStrip
                update_strategy = UpdateStrategy.ONLY_FETCH_ONCE
                this.memo = memo
                initialized = true
            }

        val copy = manga.copy()

        assertEquals(manga.url, copy.url)
        assertEquals(manga.title, copy.title)
        assertEquals(manga.altTitles, copy.altTitles)
        assertEquals(manga.thumbnail_url, copy.thumbnail_url)
        assertEquals(manga.banner, copy.banner)
        assertEquals(manga.artist, copy.artist)
        assertEquals(manga.author, copy.author)
        assertEquals(manga.status, copy.status)
        assertEquals(manga.language, copy.language)
        assertEquals(manga.originalLanguage, copy.originalLanguage)
        assertEquals(manga.contentRating, copy.contentRating)
        assertEquals(manga.rating?.score, copy.rating?.score)
        assertEquals(manga.rating?.votes, copy.rating?.votes)
        assertEquals(manga.description, copy.description)
        assertEquals(manga.genre, copy.genre)
        assertEquals(manga.genres, copy.genres)
        assertEquals(manga.externalLinks, copy.externalLinks)
        assertEquals(manga.extraInfo, copy.extraInfo)
        assertEquals(manga.trackers, copy.trackers)
        assertEquals(manga.stats, copy.stats)
        assertEquals(manga.readingMode, copy.readingMode)
        assertEquals(manga.update_strategy, copy.update_strategy)
        assertEquals(memo, copy.memo)
        assertEquals(manga.initialized, copy.initialized)
    }

    @Test
    fun `copyFrom keeps existing optional values when the update has none`() {
        val target =
            SManga.create().apply {
                title = "Old"
                author = "Old author"
                genres = listOf("Old")
                initialized = true
            }

        val update = SManga.create().apply { title = "New" }

        target.copyFrom(update)

        assertEquals("Old", target.title)
        assertEquals("Old author", target.author)
        assertEquals(listOf("Old"), target.genres)
        assertTrue(target.initialized)
    }

    @Test
    fun `copyFrom replaces provided optional values and copies state`() {
        val target = SManga.create()
        val memo = buildJsonObject { put("k", 1) }
        val update =
            SManga.create().apply {
                title = "New"
                author = "Author"
                genres = listOf("New")
                status = SManga.COMPLETED
                update_strategy = UpdateStrategy.ONLY_FETCH_ONCE
                this.memo = memo
                initialized = true
            }

        target.copyFrom(update)

        assertEquals("", target.title)
        assertEquals("Author", target.author)
        assertEquals(listOf("New"), target.genres)
        assertEquals(SManga.COMPLETED, target.status)
        assertEquals(UpdateStrategy.ONLY_FETCH_ONCE, target.update_strategy)
        assertSame(memo, target.memo)
        assertTrue(target.initialized)
    }

    @Test
    fun `original getters return the current values`() {
        val manga =
            SManga.create().apply {
                title = "Title"
                author = "Author"
                artist = "Artist"
                description = "Description"
                genre = "Genre"
                status = SManga.ONGOING
            }

        assertEquals("Title", manga.originalTitle)
        assertEquals("Author", manga.originalAuthor)
        assertEquals("Artist", manga.originalArtist)
        assertEquals("Description", manga.originalDescription)
        assertEquals("Genre", manga.originalGenre)
        assertEquals(SManga.ONGOING, manga.originalStatus)
    }

    private fun hasSameAuthorAndArtist(
        author: String,
        artist: String,
    ): Boolean {
        val manga =
            SManga.create().apply {
                this.author = author
                this.artist = artist
            }

        return manga.hasSameAuthorAndArtist
    }

    @Test
    fun `hasSameAuthorAndArtist accepts blank artists and contained names`() {
        assertTrue(hasSameAuthorAndArtist(author = "Ana", artist = "Ana"))
        assertTrue(hasSameAuthorAndArtist(author = "Ana", artist = " "))
        assertTrue(hasSameAuthorAndArtist(author = "Ana Maria", artist = "ana"))
        assertFalse(hasSameAuthorAndArtist(author = "Ana", artist = "Bob"))
    }

    @Test
    fun `content rating and reading mode expose every stub value`() {
        assertEquals(
            listOf("Everyone", "Teen", "Mature", "Adults"),
            SManga.ContentRating.entries.map { it.name },
        )
        assertEquals(
            listOf("RightToLeft", "LeftToRight", "LongStrip"),
            SManga.ReadingMode.entries.map { it.name },
        )
        assertEquals(11, SManga.Tracker.entries.size)
    }
}
