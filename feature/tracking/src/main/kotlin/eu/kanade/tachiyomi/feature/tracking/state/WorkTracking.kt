package eu.kanade.tachiyomi.feature.tracking.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.NewTrackInfo
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.sync.toRecord
import eu.kanade.tachiyomi.core.track.sync.toTrack

/** The tracks of a work in the library, and what the library knows to start a new one. */
@Inject
class WorkTracking(
    private val library: LibraryRepository,
    private val history: HistoryRepository,
    private val tracking: TrackingRepository,
    private val listener: TrackLinkListener,
) {
    suspend fun work(key: WorkKey): TrackedWork? {
        val stored = library.getWork(key) ?: return null
        val isCompleted = library.getWorkMetadata(key)?.status == COMPLETED_STATUS
        val readAt = history.getHistory(key).map { it.lastRead }.filter { it > 0 }

        return TrackedWork(
            title = stored.work.title,
            kind = stored.work.kind,
            readInfo =
                NewTrackInfo(
                    isAllRead =
                        (isCompleted || stored.chapters.size == 1) &&
                            stored.chapters.isNotEmpty() &&
                            stored.chapters.all { it.isRead },
                    lastChapterRead = lastChapterRead(stored.chapters),
                    firstReadAt = readAt.minOrNull() ?: 0L,
                    lastReadAt = readAt.maxOrNull() ?: 0L,
                ),
        )
    }

    suspend fun tracks(key: WorkKey): List<Track> = tracking.getTracking(key).map { record -> record.toTrack() }

    suspend fun save(
        key: WorkKey,
        track: Track,
    ): Boolean = tracking.saveTracking(key, track.toRecord())

    /** Saves a new link, then tells the [TrackLinkListener]. */
    suspend fun link(
        key: WorkKey,
        track: Track,
    ): Boolean {
        val isSaved = save(key, track)

        if (isSaved) listener.onLinked(key, track.syncId)

        return isSaved
    }

    suspend fun delete(
        key: WorkKey,
        syncId: Int,
    ): Boolean = tracking.deleteTracking(key, syncId)

    // J2K takes the number of the newest read chapter, by source order, when the source numbered it.
    private fun lastChapterRead(chapters: List<Chapter>): Float =
        chapters
            .filter { it.isRead }
            .minByOrNull { it.sourceOrder }
            ?.chapterNumber
            ?.takeIf { it >= 0 }
            ?.toFloat()
            ?: 0f

    private companion object {
        // SManga.COMPLETED, the status the work table keeps from the source.
        const val COMPLETED_STATUS = 2
    }
}
