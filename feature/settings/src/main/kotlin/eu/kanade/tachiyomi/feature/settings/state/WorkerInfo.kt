package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** One WorkManager work, with what J2K's Worker info prints for it. */
@Immutable
data class WorkerInfo(
    val id: String,
    val kind: WorkerKind,
    val state: WorkerState,
    val tags: List<String> = emptyList(),
    /** When a queued work runs next, in epoch milliseconds; null for the other states. */
    val nextRunMillis: Long? = null,
    /** The attempt the next run is, counted from one. */
    val attempt: Int = 1,
    /** Whether the app can start this scheduled job now, outside its schedule. */
    val isRunnable: Boolean = false,
) {
    val isCancellable: Boolean get() = state.isActive
}
