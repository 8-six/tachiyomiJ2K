package eu.kanade.tachiyomi.feature.more.state

import java.time.ZoneId
import java.time.ZoneOffset

internal class FakeStatsEnvironment(
    private val now: Long,
    private val sources: Map<Long, String> = emptyMap(),
    private val trackers: Map<Int, String> = emptyMap(),
    private val languages: Map<Long, String> = emptyMap(),
    private val downloaded: Long = 0L,
) : StatsEnvironment {
    override fun sourceName(sourceId: Long): String? = sources[sourceId]

    override fun sourceLanguage(sourceId: Long): String? = languages[sourceId]

    override fun trackerName(syncId: Int): String? = trackers[syncId]

    override fun nowMillis(): Long = now

    override fun zone(): ZoneId = ZoneOffset.UTC

    override suspend fun downloadedChapters(): Long = downloaded
}
