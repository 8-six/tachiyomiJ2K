package eu.kanade.tachiyomi.data.download

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.download.DownloadFailures
import eu.kanade.tachiyomi.core.download.DownloadKey
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.di.DefaultDispatcher
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItem
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemKey
import eu.kanade.tachiyomi.feature.downloads.state.DownloadItemStatus
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsQueue
import eu.kanade.tachiyomi.feature.downloads.state.DownloadsSnapshot
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn

/**
 * The queue screen over the download manager. Reads and reorders go to the manager; actions that change pending work
 * go through [DownloadCoordinator] so the download worker follows.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppDownloadsQueue(
    application: Application,
    private val manager: DownloadManager,
    private val downloads: DownloadCoordinator,
    @DefaultDispatcher defaultDispatcher: CoroutineDispatcher,
) : DownloadsQueue {
    private val errorText: (String) -> String = application::downloadErrorText

    // Progress arrives many times a second, so a long queue is mapped off the main thread, the newest state first.
    override val snapshots: Flow<DownloadsSnapshot> =
        manager.state
            .combine(downloads.waitingForWifi) { state, isWaiting -> state.toSnapshot(isWaiting, errorText) }
            .conflate()
            .flowOn(defaultDispatcher)

    override suspend fun pause() {
        downloads.pause()
    }

    override suspend fun resume() {
        downloads.resume()
    }

    override suspend fun cancel(keys: List<DownloadItemKey>) {
        for (key in keys) {
            downloads.cancel(key.toDownloadKey())
        }
    }

    override suspend fun cancelAll() {
        downloads.cancelAll()
    }

    override suspend fun retry(keys: List<DownloadItemKey>) {
        for (key in keys) {
            downloads.retry(key.toDownloadKey())
        }
    }

    override suspend fun delete(key: DownloadItemKey) {
        downloads.remove(key.toDownloadKey())
    }

    override suspend fun reorder(keys: List<DownloadItemKey>) {
        manager.reorder(keys.map { key -> key.toDownloadKey() })
    }

    override suspend fun clearCompleted() {
        downloads.clearCompleted()
    }
}

internal fun DownloadQueueState.toSnapshot(
    isWaitingForWifi: Boolean = false,
    errorText: (String) -> String = { error -> error },
): DownloadsSnapshot =
    DownloadsSnapshot(
        items = tasks.map { task -> task.toItem(errorText) },
        isPaused = isPaused,
        isWaitingForWifi = isWaitingForWifi,
    )

private fun DownloadTask.toItem(errorText: (String) -> String): DownloadItem =
    DownloadItem(
        key =
            DownloadItemKey(
                sourceId = key.sourceId,
                workPath = key.workPath,
                chapterPath = key.chapterPath,
            ),
        workTitle = target.work.title,
        sourceName = target.work.source.name,
        chapterTitle = target.chapter.title,
        status =
            when (status) {
                DownloadStatus.QUEUED -> DownloadItemStatus.QUEUED
                DownloadStatus.DOWNLOADING -> DownloadItemStatus.DOWNLOADING
                DownloadStatus.ERROR -> DownloadItemStatus.ERROR
                DownloadStatus.DOWNLOADED -> DownloadItemStatus.DOWNLOADED
            },
        sourceOrder = target.chapter.sourceOrder,
        downloadedPages = progress.downloadedFiles,
        totalPages = progress.totalFiles,
        error = error?.let(errorText),
        isFolderMissing = error == DownloadFailures.NO_FOLDER,
        dateUpload = target.chapter.dateUpload,
        chapterNumber = target.chapter.chapterNumber,
    )

private fun DownloadItemKey.toDownloadKey(): DownloadKey =
    DownloadKey(sourceId = sourceId, workPath = workPath, chapterPath = chapterPath)
