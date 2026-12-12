package eu.kanade.tachiyomi.ui.manga

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber
import java.io.File
import java.util.concurrent.TimeUnit

// 8SIX -->

/**
 * Keeps the manga page's suggestions on disk for a few days, so opening a manga again (also after the app restarts)
 * shows them right away without searching the source or the trackers again.
 */
object SuggestionsCache {
    private val TTL = TimeUnit.DAYS.toMillis(3)
    private const val MAX_FILES = 300

    private val json = Json { ignoreUnknownKeys = true }

    @Serializable
    data class Entry(
        val url: String,
        val title: String,
        val thumbnail: String? = null,
        /** How it relates to the manga (sequel, prequel, ...), for the related manga row; null for a suggestion. */
        val relation: String? = null,
    )

    /** What was found, and whether the trackers found it rather than the manga's source. */
    @Serializable
    data class Result(
        val fromTrackers: Boolean,
        val entries: List<Entry>,
        val savedAt: Long = System.currentTimeMillis(),
    )

    private fun dir(context: Context) = File(context.cacheDir, "manga_suggestions")

    private fun file(
        context: Context,
        key: String,
    ) = File(dir(context), "$key.json")

    /** The key of a manga's suggestions, for one way of finding them. */
    fun key(
        mangaId: Long,
        fromTrackers: Boolean,
    ) = "${mangaId}_${if (fromTrackers) "trackers" else "source"}"

    /** The key of the sequels, prequels and other related series the trackers list for a manga. */
    fun relationsKey(mangaId: Long) = "${mangaId}_relations"

    fun read(
        context: Context,
        key: String,
    ): Result? {
        val file = file(context, key)
        if (!file.exists()) return null
        return try {
            json.decodeFromString(Result.serializer(), file.readText()).takeIf { System.currentTimeMillis() - it.savedAt < TTL }
        } catch (e: Exception) {
            Timber.w(e, "Unreadable suggestions cache $key")
            file.delete()
            null
        }
    }

    fun write(
        context: Context,
        key: String,
        result: Result,
    ) {
        try {
            val dir = dir(context).apply { mkdirs() }
            file(context, key).writeText(json.encodeToString(Result.serializer(), result))
            prune(dir)
        } catch (e: Exception) {
            Timber.w(e, "Could not cache suggestions $key")
        }
    }

    /** Drops the expired files and, past [MAX_FILES], the oldest ones. */
    private fun prune(dir: File) {
        val files = dir.listFiles().orEmpty().sortedByDescending { it.lastModified() }
        val now = System.currentTimeMillis()
        files.forEachIndexed { index, file ->
            if (index >= MAX_FILES || now - file.lastModified() > TTL) file.delete()
        }
    }
}
// 8SIX <--
