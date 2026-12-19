package eu.kanade.tachiyomi.domain.track

import eu.kanade.tachiyomi.core.domain.WorkKey

/**
 * Sends reading progress to the trackers linked to a work, as J2K's `updateTrackChapterRead`. The calls that update
 * trackers return at once: the updates run in the background, never throw to the caller, and an update that can't
 * reach its tracker waits in the offline backlog and is retried later.
 */
interface TrackProgressSync {
    /**
     * J2K's `shouldTrack`: whether a reading session of [key] keeps its progress. Incognito keeps none, except for a
     * work with trackers, whose progress is kept so the trackers can follow it.
     */
    suspend fun isProgressKept(key: WorkKey): Boolean

    /** A reader reached the end of [chapterPath]; follows `pref_auto_update_manga_sync_key`. */
    fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    )

    /** The user marked [chapterPaths] read outside the reader; follows `track_marked_as_read`. */
    fun chaptersMarkedRead(
        key: WorkKey,
        chapterPaths: Collection<String>,
    )
}
