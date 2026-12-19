package eu.kanade.tachiyomi.feature.settings.state

/** The reader's on-disk chapter and page cache. Downloads are never part of it. */
interface ChapterCacheStore {
    /** The bytes the cache holds now. */
    suspend fun size(): Long

    /** Deletes the cached files and returns how many went; null when the cache could not be cleared. */
    suspend fun clear(): Int?
}
