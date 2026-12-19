package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.track.TrackProgressSync

/** Records the chapters sent to the trackers. */
internal class FakeTrackProgressSync : TrackProgressSync {
    val markedRead = mutableListOf<Collection<String>>()

    override suspend fun isProgressKept(key: WorkKey): Boolean = true

    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) = Unit

    override fun chaptersMarkedRead(
        key: WorkKey,
        chapterPaths: Collection<String>,
    ) {
        markedRead += chapterPaths
    }
}
