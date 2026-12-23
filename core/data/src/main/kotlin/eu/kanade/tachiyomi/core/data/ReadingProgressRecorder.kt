package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSaveDecision
import eu.kanade.tachiyomi.domain.session.ProgressSavePolicy
import eu.kanade.tachiyomi.domain.session.ProgressSaveRequest
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.domain.session.decide
import eu.kanade.tachiyomi.domain.track.TrackProgressSync

/**
 * Saves the progress of one reading session when [policy] allows it, and when [tracking] says the session keeps its
 * progress, which it decides once per session. A chapter that ends read is passed to [tracking] for the trackers. Not
 * thread-safe: the reader calls it from one coroutine at a time. [clock] is in epoch milliseconds.
 */
class ReadingProgressRecorder(
    private val library: LibraryRepository,
    private val key: WorkKey,
    private val kind: MediaKind,
    private val policy: ProgressSavePolicy = ProgressSavePolicy(),
    private val clock: () -> Long = System::currentTimeMillis,
    private val tracking: TrackProgressSync? = null,
) {
    private var lastSaveAt = clock()
    private var isKept: Boolean? = null

    /** The progress that is stored after the call: the saved candidate, or [saved] when nothing was written. */
    suspend fun record(
        saved: ProgressSnapshot,
        candidate: ProgressSnapshot,
        isAtChapterEnd: Boolean,
        isForced: Boolean = false,
    ): ProgressSnapshot {
        if (!isProgressKept()) return saved

        val now = clock()

        // A chapter marked unread while this session is open must not stay frozen on a stale read snapshot. Within the
        // debounce a read chapter is taken as still read, so scrolling one does not ask the database at every line.
        val isAskedAgain = isAtChapterEnd || isForced || now - lastSaveAt >= policy.debounceMillis
        val currentSaved =
            if (saved.isRead && isAskedAgain) {
                library.chapterProgress(key = key, chapterPath = candidate.chapterPath) ?: saved
            } else {
                saved
            }

        val request =
            ProgressSaveRequest(
                kind = kind,
                saved = currentSaved,
                candidate = candidate,
                elapsedSinceLastSaveMillis = (now - lastSaveAt).coerceAtLeast(0),
                isAtChapterEnd = isAtChapterEnd,
                isForced = isForced,
            )
        val progress = (policy.decide(request) as? ProgressSaveDecision.Save)?.progress
        val stored = progress?.let { library.saveReaderProgress(key = key, progress = it, previous = saved) }

        if (stored != null) lastSaveAt = now

        val result = stored ?: currentSaved

        // J2K sends the chapter whenever its end is reached, so a chapter read again still catches a tracker up.
        if (isAtChapterEnd && result.isRead) tracking?.chapterRead(key = key, chapterPath = result.chapterPath)

        return result
    }

    private suspend fun isProgressKept(): Boolean =
        isKept ?: (tracking?.isProgressKept(key) ?: true).also { isKept = it }
}
