package eu.kanade.tachiyomi.core.track.suggest

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.attribute.FileTime
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.concurrent.TimeUnit
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.writeText

class TrackSuggestionsCacheTest {
    @TempDir
    lateinit var directory: Path

    private val start = Instant.parse("2026-12-18T10:00:00Z")

    private val items = listOf(TrackSuggestion(syncId = 2, title = "Tower of God", mediaId = 7, relation = "sequel"))

    private fun cache(at: Instant = start) = TrackSuggestionsCache(directory, Clock.fixed(at, ZoneOffset.UTC))

    @Test
    fun `what was written is read back, also by a new instance`() {
        cache().write("1_abc_relations", items)

        assertEquals(items, cache().read("1_abc_relations"))
        assertNull(cache().read("1_abc_tracker_2"))
    }

    @Test
    fun `an entry is kept for three days`() {
        cache().write("key", items)

        val almost = start.plusMillis(TimeUnit.DAYS.toMillis(TrackSuggestionsCache.TTL_DAYS) - 1)
        val expired = start.plusMillis(TimeUnit.DAYS.toMillis(TrackSuggestionsCache.TTL_DAYS))

        assertEquals(items, cache(almost).read("key"))
        assertNull(cache(expired).read("key"))
    }

    @Test
    fun `an unreadable file reads as nothing and is removed`() {
        val file = directory.resolve("key.json")

        file.writeText("{not json")

        assertNull(cache().read("key"))
        assertFalse(Files.exists(file))
    }

    @Test
    fun `only the newest files are kept`() {
        val cache = cache()

        repeat(TrackSuggestionsCache.MAX_FILES) { index ->
            cache.write("key$index", items)
            Files.setLastModifiedTime(directory.resolve("key$index.json"), FileTime.fromMillis(index * 1000L))
        }

        cache.write("newest", items)

        assertEquals(TrackSuggestionsCache.MAX_FILES, directory.listDirectoryEntries("*.json").size)
        assertNull(cache.read("key0"))
        assertEquals(items, cache.read("newest"))
    }
}
