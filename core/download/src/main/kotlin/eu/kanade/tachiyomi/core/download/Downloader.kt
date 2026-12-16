package eu.kanade.tachiyomi.core.download

import kotlinx.coroutines.CancellationException
import java.io.IOException

// Source failures of any non-cancellation type become Failed outcomes.

/**
 * Downloads chapters and updates the download queue.
 *
 * The synchronous [processNext] and [runQueued] paths update the in-memory [DownloadIndex] without persisting it.
 * Production downloads use [DownloadManager], which persists the index through [DownloadIndexStore].
 */
@Suppress("LongParameterList", "TooGenericExceptionCaught")
class Downloader(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val indexStore: DownloadIndexStore,
    val queue: DownloadQueue,
    private val source: ChapterDownloadSource,
    private val options: DownloadOptions = DownloadOptions(),
    private val optionsProvider: (() -> DownloadOptions)? = null,
) {
    fun enqueue(targets: List<DownloadTarget>): List<DownloadTask> {
        val notDownloaded =
            targets.filter { target ->
                layout.findChapterArtifact(target.work, target.chapter, storage) == null
            }

        val ordered = notDownloaded.sortedByDescending { target -> target.chapter.sourceOrder }

        return queue.enqueue(ordered)
    }

    fun processNext(): DownloadOutcome? {
        if (queue.isPaused) return null
        val task = queue.nextQueued()

        return task?.let { queued ->
            queue.mark(key = queued.key, status = DownloadStatus.DOWNLOADING)
            val outcome = downloadChapter(queued.target)

            applyOutcome(queued.target, outcome)
            outcome
        }
    }

    fun runQueued(): List<DownloadOutcome> {
        val outcomes = mutableListOf<DownloadOutcome>()
        var next = processNext()

        while (next != null) {
            outcomes.add(next)
            next = if (next is DownloadOutcome.Paused) null else processNext()
        }

        return outcomes
    }

    /**
     * Downloads one chapter with bounded page concurrency. Blocking source and storage work runs on the caller's
     * dispatcher, so callers switch to their IO dispatcher before invoking this function.
     */
    suspend fun download(
        target: DownloadTarget,
        maxConcurrentPages: Int = 1,
        onProgress: suspend (DownloadProgress) -> Unit = {},
    ): DownloadOutcome {
        val content =
            try {
                source.resolveContent(target)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                return failureFrom(error)
            }

        return if (content == null) {
            DownloadOutcome.Failed("No content source")
        } else {
            try {
                val currentOptions = optionsProvider?.invoke() ?: options

                ChapterWriter(storage = storage, layout = layout, options = currentOptions).writeConcurrent(
                    target = target,
                    content = content,
                    maxConcurrentPages = maxConcurrentPages,
                    load = { url -> source.loadContent(url, target) },
                    onProgress = onProgress,
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failureFrom(error)
            }
        }
    }

    private fun applyOutcome(
        target: DownloadTarget,
        outcome: DownloadOutcome,
    ) {
        when (outcome) {
            is DownloadOutcome.Downloaded -> {
                indexStore.withLockedIndex { index ->
                    index.addChapter(target.work, layout.chapterDirName(target.chapter))
                }

                queue.mark(key = target.key, status = DownloadStatus.DOWNLOADED)
            }

            is DownloadOutcome.Failed -> {
                queue.mark(key = target.key, status = DownloadStatus.ERROR, error = outcome.reason)
            }

            DownloadOutcome.Paused -> {
                queue.mark(key = target.key, status = DownloadStatus.QUEUED)
            }
        }
    }

    private fun downloadChapter(target: DownloadTarget): DownloadOutcome {
        val content =
            try {
                source.resolve(target)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                return failureFrom(error)
            }

        return if (content == null) {
            DownloadOutcome.Failed("No content source")
        } else {
            try {
                val currentOptions = optionsProvider?.invoke() ?: options

                ChapterWriter(storage = storage, layout = layout, options = currentOptions).write(
                    target = target,
                    content = content,
                    load = source,
                    isPaused = { queue.isPaused },
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                failureFrom(error)
            }
        }
    }

    private fun failureFrom(error: Exception): DownloadOutcome.Failed {
        val fallback = if (error is IOException) "I/O error" else "Source error"

        return DownloadOutcome.Failed(error.message ?: fallback)
    }
}
