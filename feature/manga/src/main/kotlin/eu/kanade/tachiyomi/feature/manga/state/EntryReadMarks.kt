package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * J2K's read mark of one chapter, by a swipe or its menu: it shows at once and can be undone while its message is up.
 * Only then do the trackers hear of it and does its download go. Used from the main thread.
 */
internal class EntryReadMarks(
    private val key: WorkKey,
    private val chapters: ChapterRepository,
    private val followUp: EntryReadFollowUp,
    private val scope: CoroutineScope,
) {
    private var pending: Pending? = null

    suspend fun toggle(
        chapter: Chapter,
        downloads: Map<String, ChapterDownload>,
    ): EntryEvent {
        settle()

        val isRead = !chapter.isRead
        val mark = Pending(chapter)

        pending = mark

        if (isRead) followUpOnceKept(mark = mark, downloads = downloads)

        chapters.setChaptersRead(key = key, paths = listOf(chapter.path), isRead = isRead)

        return EntryEvent.MessageRaised(EntryMessage.ChapterMarked(path = chapter.path, isRead = isRead))
    }

    /** The mark stays: its message is gone, another one took its place, or the page closed. */
    fun settle() {
        pending?.run { outcome.complete(true) }
        pending = null
    }

    /** Takes the mark back at once; [restore] then stores the chapter as it was. Null when nothing waits. */
    fun takeBack(): Chapter? {
        val mark = pending

        pending = null

        return mark?.run {
            outcome.complete(false)
            chapter
        }
    }

    suspend fun restore(chapter: Chapter) {
        chapters.restoreChapterRead(
            key = key,
            chapterPath = chapter.path,
            isRead = chapter.isRead,
            position = chapter.position.index,
        )
    }

    // Closing the page keeps the mark, so what follows it outlives the page's scope.
    private fun followUpOnceKept(
        mark: Pending,
        downloads: Map<String, ChapterDownload>,
    ) {
        scope.launch {
            withContext(NonCancellable) {
                if (mark.outcome.await()) followUp.run(chapters = listOf(mark.chapter), downloads = downloads)
            }
        }
    }

    private data class Pending(
        /** As it was before the mark. */
        val chapter: Chapter,
        /** True once the mark stays, false once it is taken back. */
        val outcome: CompletableDeferred<Boolean> = CompletableDeferred(),
    )
}
