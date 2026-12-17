package eu.kanade.tachiyomi.feature.reader.novel.state

import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.domain.session.ReadingSession
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.feature.reader.shared.ReaderError
import eu.kanade.tachiyomi.feature.reader.shared.toReaderError
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/**
 * Loads the chapters next to the loaded window of the continuous mode, one at a time. The other modes never grow the
 * window, so every request is ignored there.
 */
internal class NovelChapterWindowLoader(
    private val loadText: suspend (String) -> ChapterContentResult<String>,
    private val scope: CoroutineScope,
    private val state: () -> NovelReaderUiState,
    private val session: () -> ReadingSession?,
    private val onEvent: (NovelReaderEvent) -> Unit,
) {
    private var job: Job? = null

    private val isBusy: Boolean
        get() = job?.isActive == true

    fun cancel() {
        job?.cancel()
    }

    fun appendNext() {
        val current = state()
        val next = current.chapters.lastOrNull()?.let { chapter -> chapterAfter(path = chapter.path, step = 1) }
        val isIdle = !current.isAppending && current.appendError == null && !isBusy

        if (next == null || !isIdle || !current.isGrowable()) return

        onEvent(NovelReaderEvent.AppendStarted)
        job =
            scope.launch {
                val event =
                    when (val result = loadText(next.path)) {
                        is ChapterContentResult.Failed -> {
                            NovelReaderEvent.AppendFailed(result.reason.toReaderError())
                        }

                        is ChapterContentResult.Ready -> {
                            if (result.content.isBlank()) {
                                NovelReaderEvent.AppendFailed(ReaderError.CONTENT_EMPTY)
                            } else {
                                NovelReaderEvent.ChapterAppended(next.toNovelText(result.content))
                            }
                        }
                    }

                onEvent(event)
            }
    }

    fun prependPrevious() {
        val current = state()
        val previous = current.chapters.firstOrNull()?.let { chapter -> chapterAfter(path = chapter.path, step = -1) }

        if (previous == null || isBusy || !current.isGrowable()) return

        job =
            scope.launch {
                val text = (loadText(previous.path) as? ChapterContentResult.Ready)?.content

                // The chapter above only adds context; the previous chapter button reports a failure to load it.
                if (!text.isNullOrBlank()) onEvent(NovelReaderEvent.ChapterPrepended(previous.toNovelText(text)))
            }
    }

    private fun chapterAfter(
        path: String,
        step: Int,
    ): Chapter? {
        val visible = session()?.visibleChapters.orEmpty()
        val index = visible.indexOfFirst { chapter -> chapter.path == path }

        return if (index < 0) null else visible.getOrNull(index + step)
    }

    private fun NovelReaderUiState.isGrowable(): Boolean =
        isReady && settings.readingMode == NovelReadingMode.CONTINUOUS
}

internal fun Chapter.toNovelText(text: String): NovelChapterText =
    NovelChapterText(path = path, title = title, text = text)
