package eu.kanade.tachiyomi.feature.settings.state

/**
 * J2K's copied Worker info, in English as it goes to developers: each group's works with their id, tags and state,
 * and when a queued one runs next.
 */
fun workerInfoText(
    state: WorkerInfoUiState,
    formatTime: (Long) -> String,
): String =
    buildString {
        WorkerGroup.entries.forEach { group ->
            appendLine(group.title)

            val workers = state.workersIn(group)

            if (workers.isEmpty()) appendLine("-")
            workers.forEach { worker -> appendWorker(worker, formatTime) }
        }
    }.trimEnd()

private val WorkerGroup.title: String
    get() =
        when (this) {
            WorkerGroup.ENQUEUED -> "Enqueued"
            WorkerGroup.FINISHED -> "Finished"
            WorkerGroup.RUNNING -> "Running"
        }

private fun StringBuilder.appendWorker(
    worker: WorkerInfo,
    formatTime: (Long) -> String,
) {
    appendLine("Id: ${worker.id}")
    appendLine("Tags:")
    worker.tags.forEach { tag -> appendLine(" - $tag") }
    appendLine("State: ${worker.state}")
    worker.nextRunMillis?.let { millis ->
        appendLine("Next scheduled run: ${formatTime(millis)}")
        appendLine("Attempt #${worker.attempt}")
    }

    appendLine()
}
