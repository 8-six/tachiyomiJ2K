package eu.kanade.tachiyomi.feature.settings.screens

import eu.kanade.tachiyomi.feature.settings.state.DebugInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfo
import eu.kanade.tachiyomi.feature.settings.state.WorkerInfoUiState
import eu.kanade.tachiyomi.feature.settings.state.WorkerKind
import eu.kanade.tachiyomi.feature.settings.state.WorkerState

internal val DEBUG_INFO =
    DebugInfo(
        versionName = "0.1.0",
        buildType = "release",
        commitSha = "f39045600",
        buildTime = "Dec 18, 2026 10:00",
        webView = "Android System WebView 131.0.6778.135",
        abis = listOf("arm64-v8a", "armeabi-v7a"),
        databaseBytes = 3_145_728L,
        model = "motorola moto g53 5G (cyprus64)",
        androidVersion = "14 (U1TDS34.94-12-9-10)",
    )

/** 2026-12-18 12:00 UTC. */
internal const val NEXT_RUN_MILLIS = 1_797_595_200_000L

internal val WORKERS =
    WorkerInfoUiState(
        isLoading = false,
        workers =
            listOf(
                WorkerInfo(
                    id = "4f6c2b1e-library",
                    kind = WorkerKind.LIBRARY_UPDATE,
                    state = WorkerState.ENQUEUED,
                    tags = listOf("library_update"),
                    nextRunMillis = NEXT_RUN_MILLIS,
                    isRunnable = true,
                ),
                WorkerInfo(
                    id = "77aa90c3-backup",
                    kind = WorkerKind.BACKUP,
                    state = WorkerState.FAILED,
                    tags = listOf("backup_creator"),
                ),
                WorkerInfo(
                    id = "9a1e33d0-downloads",
                    kind = WorkerKind.DOWNLOADS,
                    state = WorkerState.RUNNING,
                    tags = listOf("downloads"),
                ),
            ),
    )
