package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.Track

/** The stored tracks and chapters of a work, as the tracker sync reads and writes them. */
class TrackedWorks(
    private val library: LibraryRepository,
    private val chapters: ChapterRepository,
    private val tracking: TrackingRepository,
) {
    suspend fun tracks(key: WorkKey): List<Track> = tracking.getTracking(key).map { record -> record.toTrack() }

    suspend fun save(
        key: WorkKey,
        track: Track,
    ) {
        tracking.saveTracking(key, track.toRecord())
    }

    suspend fun chapters(key: WorkKey): List<Chapter> = library.getWork(key)?.chapters.orEmpty()

    suspend fun markRead(
        key: WorkKey,
        paths: List<String>,
    ) {
        chapters.setChaptersRead(key = key, paths = paths, isRead = true)
    }
}
