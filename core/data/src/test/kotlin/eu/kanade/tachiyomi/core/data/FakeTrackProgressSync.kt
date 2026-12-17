package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.track.TrackProgressSync

/** Records the chapters sent to the trackers; [isKept] answers whether sessions keep their progress. */
internal class FakeTrackProgressSync(
    private val isKept: Boolean = true,
) : TrackProgressSync {
    val read = mutableListOf<String>()
    var keptQuestions = 0

    override suspend fun isProgressKept(key: WorkKey): Boolean {
        keptQuestions++

        return isKept
    }

    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) {
        read += chapterPath
    }

    override fun chaptersMarkedRead(
        key: WorkKey,
        chapterPaths: Collection<String>,
    ) = Unit
}
