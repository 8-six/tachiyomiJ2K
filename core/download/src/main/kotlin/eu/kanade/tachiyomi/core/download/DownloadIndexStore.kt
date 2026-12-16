package eu.kanade.tachiyomi.core.download

import java.util.logging.Level
import java.util.logging.Logger

@Suppress("TooManyFunctions") // Thin synchronized facade over the index, codec and optional persistence.
class DownloadIndexStore(
    private val index: DownloadIndex = DownloadIndex(),
    private val persistence: DownloadIndexPersistence? = null,
    private val logWarning: (String, Throwable?) -> Unit = { message, error ->
        Logger.getLogger("TachiDownload").log(Level.WARNING, message, error)
    },
) {
    private val lock = Any()
    private var isLoaded = false

    fun getDownloadCount(work: DownloadWork): Int = withLockedIndex { loaded -> loaded.getDownloadCount(work) }

    fun <T> withLockedIndex(block: (DownloadIndex) -> T): T =
        synchronized(lock) {
            ensureLoadedLocked()
            block(index)
        }

    fun save() {
        withLockedIndex { loaded -> persist(loaded) }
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
        val store = persistence ?: return

        store.save(DownloadIndexCodec.encode(loaded.snapshot()))
    }

    @Suppress("TooGenericExceptionCaught") // An unreadable index must not stop the library from loading.
    private fun ensureLoadedLocked() {
        if (isLoaded) return

        try {
            loadIndexLocked()
        } catch (error: Exception) {
            logWarning("Ignoring unreadable download index", error)
        } finally {
            isLoaded = true
        }
    }

    private fun loadIndexLocked() {
        val payload = persistence?.load() ?: return
        val lines = payload.lines()

        if (lines.firstOrNull() != HEADER) {
            logWarning("Ignoring corrupt download index", null)
        } else {
            val hasDiscardedLines = lines.drop(1).any { line -> line.isNotEmpty() && !isValidLine(line) }

            if (hasDiscardedLines) {
                logWarning("Ignoring corrupt download index lines", null)
            }

            index.restore(DownloadIndexCodec.decode(payload))
        }
    }

    private fun isValidLine(line: String): Boolean {
        val parts = line.split('\t')

        if (parts.size != PART_COUNT || parts[0].toLongOrNull() == null) return false

        return Base64FieldCodec.decode(parts[1]) != null && Base64FieldCodec.decode(parts[2]) != null
    }

    private companion object {
        const val PART_COUNT = 3
        val HEADER: String = DownloadIndexCodec.encode(emptyMap()).substringBefore('\n')
    }
}
