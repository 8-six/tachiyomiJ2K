package eu.kanade.tachiyomi.core.track.suggest

import eu.kanade.tachiyomi.core.track.TrackJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.time.Clock
import java.util.concurrent.TimeUnit
import java.util.logging.Level
import java.util.logging.Logger
import kotlin.io.path.exists
import kotlin.io.path.getLastModifiedTime
import kotlin.io.path.listDirectoryEntries
import kotlin.io.path.readText
import kotlin.io.path.writeText

/**
 * J2K's `SuggestionsCache`: what the trackers found for a work, kept on disk for [TTL_DAYS] days so the work's page
 * shows it again without asking them, also after a restart. At most [MAX_FILES] files are kept, the newest ones.
 * Blocking: call it off the main thread.
 */
class TrackSuggestionsCache(
    private val directory: Path,
    private val clock: Clock = Clock.systemUTC(),
) {
    private val logger = Logger.getLogger(TrackSuggestionsCache::class.java.name)

    /** What was stored under [key], or null when nothing was, it expired or it can't be read. */
    fun read(key: String): List<TrackSuggestion>? {
        val file = file(key)
        val entry = if (file.exists()) decode(key = key, file = file) else null

        return entry?.takeIf { clock.millis() - it.savedAt < TTL_MILLIS }?.items
    }

    fun write(
        key: String,
        items: List<TrackSuggestion>,
    ) {
        try {
            Files.createDirectories(directory)
            file(key).writeText(TrackJson.encodeToString(Entry(savedAt = clock.millis(), items = items)))
            prune()
        } catch (error: IOException) {
            // The suggestions still show; they are only asked for again next time.
            logger.log(Level.WARNING, "Could not cache suggestions $key", error)
        }
    }

    // An expired file is ignored when read and goes once newer ones push it past MAX_FILES.
    private fun prune() {
        directory
            .listDirectoryEntries("*$EXTENSION")
            .sortedByDescending { file -> file.getLastModifiedTime().toMillis() }
            .drop(MAX_FILES)
            .forEach(Files::deleteIfExists)
    }

    private fun decode(
        key: String,
        file: Path,
    ): Entry? =
        try {
            TrackJson.decodeFromString<Entry>(file.readText())
        } catch (error: IOException) {
            logger.log(Level.WARNING, "Unreadable suggestions cache $key", error)
            null
        } catch (error: SerializationException) {
            logger.log(Level.WARNING, "Unreadable suggestions cache $key", error)
            Files.deleteIfExists(file)
            null
        }

    private fun file(key: String): Path = directory.resolve("$key$EXTENSION")

    @Serializable
    private data class Entry(
        val savedAt: Long,
        val items: List<TrackSuggestion>,
    )

    companion object {
        const val TTL_DAYS = 3L

        const val MAX_FILES = 300

        private val TTL_MILLIS = TimeUnit.DAYS.toMillis(TTL_DAYS)

        private const val EXTENSION = ".json"
    }
}
