package eu.kanade.tachiyomi.core.track.sync

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.Track
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.IOException
import java.util.logging.Level
import java.util.logging.Logger

/**
 * J2K's automatic tracker sync (`ChapterTrackSync`, `DelayedTrackingUpdateJob` and the library update's tracking
 * step) over the stored tracks of a work. Tracker calls run one at a time, so a reader's update and a library update
 * never send the same track at once. A tracker's failure is logged and, when the network may fix it, kept in the
 * [backlog]; it never reaches the caller. [scope] outlives the screens, as J2K's updates finish after the reader
 * closes.
 */
@Suppress("TooManyFunctions") // The two contracts it implements, plus the backlog's flush.
class TrackSyncer(
    private val trackers: List<TrackService>,
    private val works: TrackedWorks,
    private val conditions: TrackSyncConditions,
    private val backlog: TrackBacklog,
    private val scope: CoroutineScope,
    private val markedReadDelayMillis: Long = MARKED_READ_DELAY_MILLIS,
) : TrackProgressSync,
    LibraryTrackSync {
    private val mutex = Mutex()
    private val backlogLock = Any()
    private val markedRead = mutableMapOf<WorkKey, MarkedRead>()
    private val logger = Logger.getLogger(TrackSyncer::class.java.name)

    override suspend fun isProgressKept(key: WorkKey): Boolean =
        !conditions.isIncognito(key.sourceId) || works.tracks(key).isNotEmpty()

    override fun chapterRead(
        key: WorkKey,
        chapterPath: String,
    ) {
        if (!conditions.isUpdatedAfterReading) return

        scope.launch {
            ChapterTrackSync.newest(works.chapters(key), listOf(chapterPath))?.let { chapter -> update(key, chapter) }
        }
    }

    override fun chaptersMarkedRead(
        key: WorkKey,
        chapterPaths: Collection<String>,
    ) {
        if (!conditions.isUpdatedWhenMarkedRead || chapterPaths.isEmpty()) return

        scope.launch {
            ChapterTrackSync.newest(works.chapters(key), chapterPaths)?.let { chapter -> updateLater(key, chapter) }
        }
    }

    override suspend fun refresh(key: WorkKey) {
        sync(key = key, isRefreshingAll = true)
    }

    /**
     * J2K's refresh of one tracker from the tracking sheet: as [refresh], but a failure reaches the caller, which shows
     * it. A work the tracker doesn't link is left alone.
     */
    suspend fun refresh(
        key: WorkKey,
        syncId: Int,
    ) {
        mutex.withLock {
            val track = works.tracks(key).firstOrNull { stored -> stored.syncId == syncId }
            val service = loggedService(syncId)

            if (track != null && service != null) {
                pullOrThrow(key = key, service = service, track = track)
            }
        }
    }

    override suspend fun syncProgress(key: WorkKey) {
        sync(key = key, isRefreshingAll = false)
    }

    /**
     * Sends the waiting updates. An update the tracker no longer needs, or that it refused for good, leaves the
     * backlog too. Returns false while updates are left to retry, including ones queued during the flush.
     */
    suspend fun flushBacklog(): Boolean {
        val pending = synchronized(backlogLock) { backlog.entries() }
        val done = pending.filter { entry -> deliver(entry) }.toSet()
        val left =
            synchronized(backlogLock) {
                (backlog.entries() - done).also(backlog::save)
            }

        return left.isEmpty()
    }

    // J2K waits before it sends a mark from the chapter list, so marking many chapters in a row sends only the last.
    private fun updateLater(
        key: WorkKey,
        chapter: Float,
    ) {
        synchronized(markedRead) {
            val waiting = markedRead[key]

            if (waiting == null || waiting.chapter < chapter) {
                waiting?.run { job.cancel() }

                val job =
                    scope.launch(start = CoroutineStart.LAZY) {
                        delay(markedReadDelayMillis)
                        update(key, chapter)
                        synchronized(markedRead) {
                            if (markedRead[key]?.chapter == chapter) markedRead.remove(key)
                        }
                    }

                markedRead[key] = MarkedRead(chapter = chapter, job = job)
                job.start()
            }
        }
    }

    private suspend fun update(
        key: WorkKey,
        chapter: Float,
    ) {
        val waiting =
            mutex.withLock {
                val behind = works.tracks(key).filter { track -> chapter > track.lastChapterRead }

                behind.mapNotNull { track ->
                    PendingTrackUpdate(key = key, syncId = track.syncId, chapter = chapter).takeIf {
                        isLeftWaiting(key = key, track = track, chapter = chapter)
                    }
                }
            }

        if (waiting.isNotEmpty()) enqueue(waiting)
    }

    // Offline, J2K queues the update instead of trying it; online, only a failure the network may fix is queued.
    private suspend fun isLeftWaiting(
        key: WorkKey,
        track: Track,
        chapter: Float,
    ): Boolean {
        val service = loggedService(track.syncId)

        return when {
            service == null -> {
                false
            }

            !conditions.isOnline -> {
                true
            }

            else -> {
                val failure = send(key = key, service = service, track = track.copy(lastChapterRead = chapter))

                failure?.isRetryable() == true
            }
        }
    }

    private fun enqueue(updates: List<PendingTrackUpdate>) {
        synchronized(backlogLock) {
            val stored = backlog.entries().mapNotNull(PendingTrackUpdate::decode)
            val merged =
                updates.map { update ->
                    val older = stored.firstOrNull { entry -> entry.isSameTrack(update) }

                    if (older != null && older.chapter > update.chapter) older else update
                }

            val kept = stored.filterNot { entry -> updates.any { update -> entry.isSameTrack(update) } }

            backlog.save((kept + merged).mapTo(mutableSetOf()) { entry -> entry.toEntry() })
        }

        backlog.scheduleFlush()
    }

    // True when the entry is done with: sent, no longer needed, unreadable or refused for good.
    private suspend fun deliver(entry: String): Boolean {
        val update = PendingTrackUpdate.decode(entry) ?: return true

        return mutex.withLock {
            val track = works.tracks(update.key).firstOrNull { stored -> stored.syncId == update.syncId }
            val service = loggedService(update.syncId)

            if (track == null || service == null || update.chapter <= track.lastChapterRead) {
                true
            } else {
                val failure = send(update.key, service, track.copy(lastChapterRead = update.chapter))

                failure?.isRetryable() != true
            }
        }
    }

    private suspend fun sync(
        key: WorkKey,
        isRefreshingAll: Boolean,
    ) {
        mutex.withLock {
            works.tracks(key).forEach { track ->
                val service = loggedService(track.syncId)
                val isTwoWay = service != null && isTwoWay(service)

                if (service != null && (isRefreshingAll || isTwoWay)) {
                    syncTrack(key = key, service = service, track = track, isTwoWay = isTwoWay)
                }
            }
        }
    }

    // A tracker's parser may throw anything for a reply it doesn't expect; one tracker must not stop the others.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun syncTrack(
        key: WorkKey,
        service: TrackService,
        track: Track,
        isTwoWay: Boolean,
    ) {
        try {
            pull(key = key, service = service, track = track, isTwoWay = isTwoWay)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Tracker ${service.id} could not sync a work", error)
        }
    }

    // The caller handles only IOException, so a reply the tracker's parser chokes on becomes one.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun pullOrThrow(
        key: WorkKey,
        service: TrackService,
        track: Track,
    ) {
        try {
            pull(key = key, service = service, track = track, isTwoWay = isTwoWay(service))
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw error as? IOException ?: TrackerException.InvalidResponse(syncId = service.id, cause = error)
        }
    }

    private suspend fun pull(
        key: WorkKey,
        service: TrackService,
        track: Track,
        isTwoWay: Boolean,
    ) {
        val remote = service.refresh(track)

        works.save(key, remote)

        if (isTwoWay) syncChapters(key = key, service = service, remote = remote)
    }

    private fun isTwoWay(service: TrackService): Boolean =
        service is EnhancedTrackService || conditions.isProgressSyncedFromTrackers

    // The tracker moves only forward: it gets the local progress only when that is further along.
    private suspend fun syncChapters(
        key: WorkKey,
        service: TrackService,
        remote: Track,
    ) {
        val plan = ChapterTrackSync.plan(works.chapters(key), remote.lastChapterRead)

        if (plan.chaptersToMarkRead.isNotEmpty()) works.markRead(key, plan.chaptersToMarkRead)

        if (plan.localLastRead > remote.lastChapterRead) {
            works.save(key, service.update(remote.copy(lastChapterRead = plan.localLastRead)))
        }
    }

    // Null when the update landed. A tracker's parser may throw anything for a reply it doesn't expect.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun send(
        key: WorkKey,
        service: TrackService,
        track: Track,
    ): Exception? =
        try {
            works.save(key, service.update(track, setToRead = true))
            null
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            logger.log(Level.WARNING, "Tracker ${service.id} could not take the progress", error)
            error
        }

    private fun loggedService(syncId: Int): TrackService? =
        trackers.firstOrNull { service -> service.id == syncId }?.takeIf { service -> service.isLogged }

    // The network or the tracker's server may recover; a refusal (login, missing entry, bad request) won't.
    private fun Exception.isRetryable(): Boolean =
        when (this) {
            is TrackerException.Http -> code >= SERVER_ERROR
            is TrackerException -> false
            is IOException -> true
            else -> false
        }

    private fun PendingTrackUpdate.isSameTrack(other: PendingTrackUpdate): Boolean =
        key == other.key && syncId == other.syncId

    private data class MarkedRead(
        val chapter: Float,
        val job: Job,
    )

    companion object {
        const val MARKED_READ_DELAY_MILLIS = 3_000L
        private const val SERVER_ERROR = 500
    }
}
