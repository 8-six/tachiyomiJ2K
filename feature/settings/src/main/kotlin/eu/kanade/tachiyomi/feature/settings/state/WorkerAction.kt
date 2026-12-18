package eu.kanade.tachiyomi.feature.settings.state

import androidx.compose.runtime.Immutable

/** An action on one work that waits for the user's confirmation. */
@Immutable
data class WorkerAction(
    val worker: WorkerInfo,
    val type: WorkerActionType,
)
