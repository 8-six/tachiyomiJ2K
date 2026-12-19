package eu.kanade.tachiyomi.data.stats

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.core.download.DownloadLayout
import eu.kanade.tachiyomi.core.download.DownloadWorkKey
import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.more.state.StatsEnvironment
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * Statistics names sources as the download folders do and trackers by the logged-in services, which also turn their
 * scores into 10 points; the downloaded chapters come from the download index.
 */
internal class AppStatsEnvironment(
    private val registry: SourceRegistry,
    private val trackers: TrackerCatalog,
    private val downloads: DownloadIndexStore,
    private val library: LibraryRepository,
    private val ioDispatcher: CoroutineDispatcher,
) : StatsEnvironment {
    override fun sourceName(sourceId: Long): String? = downloadSourceName(registry = registry, sourceId = sourceId)

    override fun sourceLanguage(sourceId: Long): String? = registry.get(sourceId)?.run { language.ifBlank { null } }

    override fun tenPointScore(
        syncId: Int,
        score: Double,
    ): Double? = trackers.service(syncId)?.run { get10PointScore(score.toFloat()).toDouble() }

    override fun trackerName(syncId: Int): String? = trackers.service(syncId)?.name

    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun zone(): ZoneId = ZoneId.systemDefault()

    // J2K counts the chapters of library works only; the index holds every work with downloads.
    override suspend fun downloadedChapters(): Long {
        val libraryKeys =
            library
                .getLibraryEntries()
                .mapTo(mutableSetOf()) { entry ->
                    DownloadWorkKey(sourceId = entry.key.sourceId, workPath = entry.key.path)
                }

        return withContext(ioDispatcher) {
            downloads.withLockedIndex { index ->
                index
                    .snapshot()
                    .filterKeys { key -> key in libraryKeys }
                    .values
                    .sumOf { names ->
                        names.count { name -> !name.endsWith(DownloadLayout.TMP_SUFFIX) }.toLong()
                    }
            }
        }
    }
}
