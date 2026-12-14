package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.ExtensionUpdateCheckKey

interface NotifiedUpdatesStore {
    /** A missing or unreadable store reads as empty: the worst case is one repeated notification. */
    suspend fun read(): Set<ExtensionUpdateCheckKey>

    /** @throws java.io.IOException when the keys cannot be stored. */
    suspend fun write(keys: Set<ExtensionUpdateCheckKey>)
}
