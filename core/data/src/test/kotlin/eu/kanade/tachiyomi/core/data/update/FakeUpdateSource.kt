package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.UpdateStrategy
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.delay
import java.io.IOException

/** Runs on one test dispatcher, so the plain counters need no locking. */
internal class FakeUpdateSource(
    private val missingSources: Set<Long> = emptySet(),
    private val fetchDelayMillis: Long = 0L,
) : LibraryUpdateSource {
    val chapterLists = mutableMapOf<WorkKey, List<SourceChapter>>()
    val failing = mutableSetOf<WorkKey>()
    val gates = mutableMapOf<WorkKey, CompletableDeferred<Unit>>()
    val fetched = mutableListOf<WorkKey>()
    val covers = mutableMapOf<WorkKey, String>()
    private val activeBySource = mutableMapOf<Long, Int>()
    var maxActive = 0
        private set
    var maxActivePerSource = 0
        private set

    var isUnmetered = false

    var updateStrategy = UpdateStrategy.ALWAYS_UPDATE

    override fun isMetered(sourceId: Long): Boolean = !isUnmetered

    override fun isAvailable(sourceId: Long): Boolean = sourceId !in missingSources

    override fun sourceName(sourceId: Long): String? = if (isAvailable(sourceId)) "Source $sourceId" else null

    override suspend fun details(key: WorkKey): SourceWorkDetails =
        SourceWorkDetails(
            title = "Details ${key.path}",
            thumbnailUrl = covers[key],
            updateStrategy = updateStrategy,
        )

    override suspend fun chapters(key: WorkKey): List<SourceChapter> {
        fetched += key
        activeBySource[key.sourceId] = activeBySource.getOrDefault(key.sourceId, 0) + 1
        maxActive = maxOf(a = maxActive, b = activeBySource.values.sum())
        maxActivePerSource = maxOf(a = maxActivePerSource, b = activeBySource.getValue(key.sourceId))

        try {
            delay(fetchDelayMillis)
            gates[key]?.await()

            if (key in failing) throw IOException("HTTP 500 for ${key.path}")

            return chapterLists[key] ?: listOf(SourceChapter(path = "${key.path}/1", title = "Chapter 1"))
        } finally {
            activeBySource[key.sourceId] = activeBySource.getValue(key.sourceId) - 1
        }
    }
}
