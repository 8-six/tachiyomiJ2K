package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.WorkerGroup
import eu.kanade.tachiyomi.feature.settings.state.WorkerKind
import eu.kanade.tachiyomi.feature.settings.state.WorkerState

@get:StringRes
internal val WorkerKind.labelRes: Int
    get() =
        when (this) {
            WorkerKind.LIBRARY_UPDATE -> R.string.worker_library_update
            WorkerKind.EXTENSION_UPDATES -> R.string.worker_extension_updates
            WorkerKind.BACKUP -> R.string.worker_backup
            WorkerKind.APP_UPDATE_CHECK -> R.string.worker_app_update_check
            WorkerKind.APP_UPDATE_DOWNLOAD -> R.string.worker_app_update_download
            WorkerKind.DOWNLOADS -> R.string.worker_downloads
            WorkerKind.TRACKING -> R.string.worker_tracking
            WorkerKind.OTHER -> R.string.worker_other
        }

@get:StringRes
internal val WorkerState.labelRes: Int
    get() =
        when (this) {
            WorkerState.ENQUEUED -> R.string.worker_state_enqueued
            WorkerState.BLOCKED -> R.string.worker_state_blocked
            WorkerState.RUNNING -> R.string.worker_state_running
            WorkerState.SUCCEEDED -> R.string.worker_state_succeeded
            WorkerState.FAILED -> R.string.worker_state_failed
            WorkerState.CANCELLED -> R.string.worker_state_cancelled
        }

@get:StringRes
internal val WorkerGroup.titleRes: Int
    get() =
        when (this) {
            WorkerGroup.ENQUEUED -> R.string.worker_group_enqueued
            WorkerGroup.FINISHED -> R.string.worker_group_finished
            WorkerGroup.RUNNING -> R.string.worker_group_running
        }
