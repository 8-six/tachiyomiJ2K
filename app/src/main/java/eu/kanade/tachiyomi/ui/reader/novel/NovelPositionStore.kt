package eu.kanade.tachiyomi.ui.reader.novel

import android.content.Context
import eu.kanade.tachiyomi.novel.document.NovelLocation
import eu.kanade.tachiyomi.util.system.launchIO
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.channels.Channel
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import timber.log.Timber

// 8SIX -->

/** One ordered writer outlives the reader. Its queued writes only own detached snapshots. */
internal object NovelProgressWriter {
    private val writes = Channel<() -> Unit>(Channel.UNLIMITED)

    init {
        launchIO {
            for (write in writes) {
                try {
                    write()
                } catch (e: Exception) {
                    Timber.w(e, "Could not save novel reading progress")
                }
            }
        }
    }

    fun write(block: () -> Unit) {
        writes.trySend(block)
    }

    suspend fun drain() {
        val marker = CompletableDeferred<Unit>()
        write { marker.complete(Unit) }
        marker.await()
    }
}

/** Private metadata augments the legacy offset. It does not participate in backup. */
internal class NovelPositionStore(
    context: Context,
) {
    @Serializable
    data class Entry(
        val storedOffset: Int,
        val location: NovelLocation,
        val savedAt: Long = System.currentTimeMillis(),
    )

    private val preferences = context.getSharedPreferences("novel_positions", Context.MODE_PRIVATE)

    fun load(
        chapterId: Long,
        offset: Int,
    ): NovelLocation? =
        preferences
            .getString(chapterId.toString(), null)
            ?.let(::decode)
            ?.takeIf { it.storedOffset == offset }
            ?.location

    fun save(
        chapterId: Long,
        offset: Int,
        location: NovelLocation,
    ) {
        val key = chapterId.toString()
        val edit = preferences.edit()
        // shortcut: bounded by chapter count; use a database only if the metadata needs a larger budget.
        if (!preferences.contains(key) && preferences.all.size >= MAX_ENTRIES) {
            val oldest =
                preferences.all.entries.minByOrNull { (_, value) ->
                    (value as? String)?.let(::decode)?.savedAt ?: Long.MIN_VALUE
                }
            oldest?.let { edit.remove(it.key) }
        }
        edit.putString(key, Json.encodeToString(Entry(offset, location))).commit()
    }

    private fun decode(value: String) = runCatching { Json.decodeFromString<Entry>(value) }.getOrNull()

    private companion object {
        const val MAX_ENTRIES = 256
    }
}
// 8SIX <--
