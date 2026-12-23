package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.data.ReadingProgressRecorder
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.session.ProgressSnapshot
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private const val TRAILING_SAVE_MILLIS = 1_000L

/**
 * The shown offset of the open chapter and the stored progress of each chapter the session touched, written through
 * the recorder one save at a time. Stored progress is kept per chapter because the continuous reader can leave a
 * chapter while one of its saves still waits for the lock. [toStored] turns a shown offset into the stored one, and
 * [onRead] hears of a chapter whose stored state just turned read,
 * [onOpen] of each chapter the reader opens. [pagesLeft] gives the percent left at a shown offset, null when the
 * chapter is not loaded.
 */
@Suppress("LongParameterList") // The recorder's collaborators and the two download hooks of the reader.
internal class NovelProgressTracker(
    private val key: WorkKey,
    private val toStored: (chapterPath: String, offset: Long) -> Long,
    private val recorder: ReadingProgressRecorder,
    private val exitProgress: ReaderExitProgress,
    private val scope: CoroutineScope,
    private val onRead: (chapterPath: String) -> Unit = {},
    private val onOpen: (chapterPath: String) -> Unit = {},
    private val pagesLeft: (chapterPath: String, offset: Long) -> Int? = { _, _ -> null },
) {
    private val mutex = Mutex()
    private val saved = mutableMapOf<String, ProgressSnapshot>()
    private var candidate: ProgressSnapshot? = null
    private var isAtEnd: Boolean = false
    private var trailing: Job? = null

    fun open(
        chapter: Chapter,
        offset: Long,
    ) {
        if (chapter.path !in saved) {
            saved[chapter.path] =
                ProgressSnapshot(chapterPath = chapter.path, position = chapter.position, isRead = chapter.isRead)
        }

        candidate = snapshot(chapterPath = chapter.path, offset = offset)
        isAtEnd = false
        trailing?.cancel()
        onOpen(chapter.path)
    }

    fun record(
        chapterPath: String,
        offset: Long,
        isEnd: Boolean,
    ) {
        val shown = snapshot(chapterPath = chapterPath, offset = offset)

        candidate = shown
        isAtEnd = isEnd
        scope.launch { mutex.withLock { store(shown = shown, isEnd = isEnd, isForced = false) } }

        // The recorder skips a line shown too soon after a save, so the line the reading stops at is saved after it.
        trailing?.cancel()
        trailing =
            scope.launch {
                delay(TRAILING_SAVE_MILLIS)
                mutex.withLock { if (candidate == shown) store(shown = shown, isEnd = isEnd, isForced = true) }
            }
    }

    /**
     * Saves the open chapter at [offset], or at its end when [isEnd], without waiting, and opens [next] at
     * [nextOffset]. [onSaved] gets what is stored for the chapter that was left.
     */
    fun leave(
        offset: Long,
        isEnd: Boolean,
        next: Chapter,
        nextOffset: Long,
        onSaved: (ProgressSnapshot) -> Unit,
    ) {
        val left = candidate?.run { snapshot(chapterPath = chapterPath, offset = offset) }

        if (left != null) {
            scope.launch {
                mutex.withLock { onSaved(store(shown = left, isEnd = isEnd, isForced = true)) }
            }
        }

        open(chapter = next, offset = nextOffset)
    }

    /** Saves without waiting, for a reader that is leaving the screen. */
    fun saveOnExit() {
        val shown = candidate ?: return

        exitProgress.save(
            key = key,
            progress = shown.copy(isRead = shown.isRead || isAtEnd),
            previous = saved[shown.chapterPath],
        )
    }

    /** Saves before a chapter change and returns what is stored for the open chapter. */
    suspend fun saveNow(): ProgressSnapshot? =
        mutex.withLock {
            candidate?.let { shown -> store(shown = shown, isEnd = isAtEnd, isForced = true) }
        }

    private suspend fun store(
        shown: ProgressSnapshot,
        isEnd: Boolean,
        isForced: Boolean,
    ): ProgressSnapshot {
        val stored =
            recorder.record(
                saved = saved[shown.chapterPath] ?: shown,
                candidate = shown,
                isAtChapterEnd = isEnd,
                isForced = isForced,
            )

        val hasBeenRead = saved[shown.chapterPath]?.isRead == true

        saved[shown.chapterPath] = stored

        if (stored.isRead && !hasBeenRead) onRead(shown.chapterPath)

        return stored
    }

    private fun snapshot(
        chapterPath: String,
        offset: Long,
    ): ProgressSnapshot =
        ProgressSnapshot(
            chapterPath = chapterPath,
            position = ReadingPosition.Text(toStored(chapterPath, offset)),
            isRead = false,
            pagesLeft = pagesLeft(chapterPath, offset),
        )
}
