package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.core.data.ReadingProgressRecorder
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The open chapter's saved and shown positions, written through the recorder one save at a time. [onRead] hears of a
 * chapter whose stored state just turned read, [onOpen] of each chapter the reader opens.
 */
internal class ReaderProgressTracker(
    private val key: WorkKey,
    private val recorder: ReadingProgressRecorder,
    private val exitProgress: ReaderExitProgress,
    private val scope: CoroutineScope,
    private val onRead: (chapterPath: String) -> Unit = {},
    private val onOpen: (chapterPath: String) -> Unit = {},
) {
    private val mutex = Mutex()
    private var saved: ProgressSnapshot? = null
    private var candidate: ProgressSnapshot? = null
    private var isAtEnd: Boolean = false

    val savedProgress: ProgressSnapshot?
        get() = saved

    fun open(
        chapter: Chapter,
        page: Int,
    ) {
        saved = ProgressSnapshot(chapterPath = chapter.path, position = chapter.position, isRead = chapter.isRead)
        candidate = snapshot(chapterPath = chapter.path, page = page)
        isAtEnd = false
        onOpen(chapter.path)
    }

    fun record(
        chapterPath: String,
        page: Int,
        isEnd: Boolean,
    ) {
        val shown = snapshot(chapterPath = chapterPath, page = page)

        candidate = shown
        isAtEnd = isEnd
        scope.launch {
            mutex.withLock {
                store(recorder.record(saved = saved ?: shown, candidate = shown, isAtChapterEnd = isEnd))
            }
        }
    }

    /** Saves without waiting, for a reader that is leaving the screen. */
    fun saveOnExit() {
        val shown = candidate ?: return

        exitProgress.save(key = key, progress = shown.copy(isRead = shown.isRead || isAtEnd), previous = saved)
    }

    /** Saves before a chapter change and returns what is stored. */
    suspend fun saveNow(): ProgressSnapshot? =
        mutex.withLock {
            val shown = candidate

            if (shown != null) {
                store(
                    recorder.record(
                        saved = saved ?: shown,
                        candidate = shown,
                        isAtChapterEnd = isAtEnd,
                        isForced = true,
                    ),
                )
            }

            saved
        }

    private fun store(stored: ProgressSnapshot) {
        val hasBeenRead = saved?.run { isRead && chapterPath == stored.chapterPath } == true

        saved = stored

        if (stored.isRead && !hasBeenRead) onRead(stored.chapterPath)
    }

    private fun snapshot(
        chapterPath: String,
        page: Int,
    ): ProgressSnapshot =
        ProgressSnapshot(chapterPath = chapterPath, position = ReadingPosition.Page(page.toLong()), isRead = false)
}
