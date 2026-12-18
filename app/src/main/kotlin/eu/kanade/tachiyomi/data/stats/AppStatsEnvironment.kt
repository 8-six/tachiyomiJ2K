package eu.kanade.tachiyomi.data.stats

import eu.kanade.tachiyomi.data.download.downloadSourceName
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.more.state.StatsEnvironment
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import java.time.ZoneId

/** Statistics names sources as the download folders do, and trackers by the logged-in services. */
internal class AppStatsEnvironment(
    private val registry: SourceRegistry,
    private val trackers: TrackerCatalog,
) : StatsEnvironment {
    override fun sourceName(sourceId: Long): String? = downloadSourceName(registry = registry, sourceId = sourceId)

    override fun trackerName(syncId: Int): String? = trackers.service(syncId)?.name

    override fun nowMillis(): Long = System.currentTimeMillis()

    override fun zone(): ZoneId = ZoneId.systemDefault()
}
