package eu.kanade.tachiyomi.feature.settings.state

/** WorkManager's work states, each in the group J2K's Worker info lists it under. */
enum class WorkerState(
    val group: WorkerGroup,
) {
    ENQUEUED(WorkerGroup.ENQUEUED),

    /** Waits for another work to finish first; J2K left it out, it is shown with the queued ones. */
    BLOCKED(WorkerGroup.ENQUEUED),
    RUNNING(WorkerGroup.RUNNING),
    SUCCEEDED(WorkerGroup.FINISHED),
    FAILED(WorkerGroup.FINISHED),
    CANCELLED(WorkerGroup.FINISHED),
    ;

    val isActive: Boolean get() = group != WorkerGroup.FINISHED
}
