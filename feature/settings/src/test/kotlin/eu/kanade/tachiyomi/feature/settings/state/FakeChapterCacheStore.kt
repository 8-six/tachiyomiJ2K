package eu.kanade.tachiyomi.feature.settings.state

internal const val CACHE_BYTES = 4_096L

/** Holds two files of [CACHE_BYTES] in all until cleared. */
internal class FakeChapterCacheStore : ChapterCacheStore {
    var clears = 0
    var isFailing = false
    private var bytes = CACHE_BYTES

    override suspend fun size(): Long = bytes

    override suspend fun clear(): Int? {
        clears += 1

        if (isFailing) return null

        bytes = 0L

        return 2
    }
}
