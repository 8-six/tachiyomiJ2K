package eu.kanade.tachiyomi.data.track

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.track.TrackProgressSync

/** A [TrackProgressSync] that records what reached it; [isKept] false plays an incognito session. */
class FakeTrackProgressSync(
    private val isKept: Boolean = true,
) : TrackProgressSync {
    val read = mutableListOf<String>()
    val markedRead = mutableListOf<Collection<String>>()

    override suspend fun isProgressKept(key: WorkKey): Boolean = isKept

    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) {
        read += chapterPath
    }

    override fun chaptersMarkedRead(
        key: WorkKey,
        chapterPaths: Collection<String>,
    ) {
        markedRead += chapterPaths
    }
}
