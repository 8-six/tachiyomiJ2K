package eu.kanade.tachiyomi.core.data

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSaveDecision
import eu.kanade.tachiyomi.domain.session.ProgressSavePolicy
import eu.kanade.tachiyomi.domain.session.ProgressSaveRequest
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.domain.session.decide

/**
 * Saves the progress of one reading session when [policy] allows it. Not thread-safe: the reader calls it from one
 * coroutine at a time. [clock] is in epoch milliseconds.
 */
class ReadingProgressRecorder(
    private val library: LibraryRepository,
    private val key: WorkKey,
    private val kind: MediaKind,
    private val policy: ProgressSavePolicy = ProgressSavePolicy(),
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var lastSaveAt = clock()

    /** The progress that is stored after the call: the saved candidate, or [saved] when nothing was written. */
    suspend fun record(
        saved: ProgressSnapshot,
        candidate: ProgressSnapshot,
        isAtChapterEnd: Boolean,
        isForced: Boolean = false,
    ): ProgressSnapshot {
        val now = clock()
        // A chapter marked unread while this session is open must not stay frozen on a stale read snapshot.
        val currentSaved =
            if (saved.isRead) {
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
        val progress = (policy.decide(request) as? ProgressSaveDecision.Save)?.progress ?: return currentSaved
        val stored = library.saveReaderProgress(key = key, progress = progress, previous = saved)

        if (stored != null) lastSaveAt = now

        return stored ?: currentSaved
    }
}
