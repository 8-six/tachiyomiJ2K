package eu.kanade.tachiyomi.data.download

import android.util.Log
import eu.kanade.tachiyomi.core.download.DownloadIndex
import eu.kanade.tachiyomi.core.download.DownloadIndexCodec
import eu.kanade.tachiyomi.core.download.DownloadIndexPersistence
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import java.util.Base64

/**
 * Serializes access to the single [DownloadIndex] shared by the library and migration.
 *
 * The index is loaded from [persistence] on first use, never during construction. Callers reach these methods from
 * repository or relocator operations already running on the injected IO dispatcher.
 */
class DownloadIndexStore(
    private val index: DownloadIndex,
    private val persistence: DownloadIndexPersistence,
) {
    private val lock = Any()
    private var isLoaded = false

    fun getDownloadCount(work: DownloadWork): Int = withLockedIndex { loaded -> loaded.getDownloadCount(work) }

    fun <T> withLockedIndex(block: (DownloadIndex) -> T): T =
        synchronized(lock) {
            ensureLoaded()
            block(index)
        }

    fun save() {
        withLockedIndex(::persist)
    }

    fun applySnapshotChanges(
        before: Map<DownloadWorkKey, Set<String>>,
        after: Map<DownloadWorkKey, Set<String>>,
        save: Boolean,
    ) {
        withLockedIndex { loaded ->
            val merged = loaded.snapshot().toMutableMap()

            for (key in before.keys + after.keys) {
                val beforeNames = before[key].orEmpty()
                val afterNames = after[key].orEmpty()
                val added = afterNames - beforeNames
                val removed = beforeNames - afterNames

                if (added.isEmpty() && removed.isEmpty()) continue

                val names = merged[key].orEmpty() - removed + added

                if (names.isEmpty()) {
                    merged.remove(key)
                } else {
                    merged[key] = names
                }
            }

            loaded.restore(merged)

            if (save) {
                persist(loaded)
            }
        }
    }

    private fun persist(loaded: DownloadIndex) {
        persistence.save(DownloadIndexCodec.encode(loaded.snapshot()))
    }

    @Suppress("TooGenericExceptionCaught") // A damaged or unreadable index must not stop the library from loading.
    private fun ensureLoaded() {
        if (isLoaded) return

        try {
            persistence.load()?.let(::applyPayload)
        } catch (error: Exception) {
            Log.w(TAG, "Ignoring unreadable download index", error)
        } finally {
            isLoaded = true
        }
    }

    private fun applyPayload(payload: String) {
        val lines = payload.lines()

        if (lines.firstOrNull() != HEADER) {
            Log.w(TAG, "Ignoring corrupt download index")

            return
        }

        val hasDiscardedLines = lines.drop(1).any { line -> line.isNotEmpty() && !isValidLine(line) }

        if (hasDiscardedLines) {
            Log.w(TAG, "Ignoring corrupt download index lines")
        }

        index.restore(DownloadIndexCodec.decode(payload))
    }

    private fun isValidLine(line: String): Boolean {
        val parts = line.split('\t')

        if (parts.size != PART_COUNT || parts[0].toLongOrNull() == null) return false

        return decodeFieldOrNull(parts[1]) != null && decodeFieldOrNull(parts[2]) != null
    }

    private fun decodeFieldOrNull(value: String): String? =
        try {
            String(Base64.getUrlDecoder().decode(value), Charsets.UTF_8)
        } catch (_: IllegalArgumentException) {
            null
        }

    private companion object {
        const val TAG = "DownloadIndex"
        const val PART_COUNT = 3
        val HEADER: String = DownloadIndexCodec.encode(emptyMap()).substringBefore('\n')
    }
}
