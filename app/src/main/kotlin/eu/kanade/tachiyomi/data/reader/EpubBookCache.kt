package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.source.local.EpubBook
import java.io.File

/**
 * Keeps the last [capacity] local EPUB books open, so reading the sections of one book, and their images, opens the
 * archive and parses its package document once instead of once per section. A book is keyed by its path, size and
 * modification time, so a replaced file is opened again. An evicted book closes once no reader is using it.
 */
internal class EpubBookCache(
    private val capacity: Int = DEFAULT_CAPACITY,
    private val open: (File) -> EpubBook? = EpubBook::open,
) {
    private val entries = ArrayDeque<Entry>()

    /** Runs [block] with the open book of [file]; null when the file is not a readable EPUB. */
    fun <T> withBook(
        file: File,
        block: (EpubBook) -> T,
    ): T? {
        val entry = acquire(file) ?: return null

        return try {
            block(entry.book)
        } finally {
            release(entry)
        }
    }

    /** Closes every book once its readers are done; later reads open them again. */
    @Synchronized
    fun clear() {
        while (entries.isNotEmpty()) evict(entries.removeFirst())
    }

    @Synchronized
    private fun acquire(file: File): Entry? {
        val key = Key(path = file.absolutePath, length = file.length(), modified = file.lastModified())
        val cached = entries.firstOrNull { entry -> entry.key == key }
        val entry =
            if (cached != null) {
                entries.remove(cached)
                cached
            } else {
                // The same path with another size or time is a replaced file: its old book is stale.
                entries.filter { stale -> stale.key.path == key.path }.forEach { stale ->
                    entries.remove(stale)
                    evict(stale)
                }

                open(file)?.let { book -> Entry(key = key, book = book) }
            }

        if (entry != null) {
            entries.addLast(entry)
            entry.users += 1

            while (entries.size > capacity) evict(entries.removeFirst())
        }

        return entry
    }

    @Synchronized
    private fun release(entry: Entry) {
        entry.users -= 1

        if (entry.isEvicted && entry.users == 0) entry.book.close()
    }

    private fun evict(entry: Entry) {
        entry.isEvicted = true

        if (entry.users == 0) entry.book.close()
    }

    private data class Key(
        val path: String,
        val length: Long,
        val modified: Long,
    )

    // Mutable bookkeeping compared by identity, which a data class would replace with value equality.
    @Suppress("UseDataClass")
    private class Entry(
        val key: Key,
        val book: EpubBook,
    ) {
        var users: Int = 0
        var isEvicted: Boolean = false
    }

    private companion object {
        const val DEFAULT_CAPACITY = 2
    }
}
