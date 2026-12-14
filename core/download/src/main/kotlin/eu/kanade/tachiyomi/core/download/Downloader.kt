package eu.kanade.tachiyomi.core.download

class Downloader(
    private val storage: DownloadStorage,
    private val layout: DownloadLayout,
    private val index: DownloadIndex,
    val queue: DownloadQueue,
    private val source: ChapterDownloadSource,
    options: DownloadOptions = DownloadOptions(),
) {
    private val writer = ChapterWriter(storage = storage, layout = layout, options = options)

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

    private fun applyOutcome(
        target: DownloadTarget,
        outcome: DownloadOutcome,
    ) {
        when (outcome) {
            is DownloadOutcome.Downloaded -> {
                index.addChapter(target.work, layout.chapterDirName(target.chapter))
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
        val content = source.resolve(target)

        return if (content == null) {
            DownloadOutcome.Failed("No content source")
        } else {
            writer.write(
                target = target,
                content = content,
                load = source,
                isPaused = { queue.isPaused },
            )
        }
    }
}
