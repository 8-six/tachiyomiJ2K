package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails
import eu.kanade.tachiyomi.domain.library.update.SourceWorkUpdate
import kotlinx.coroutines.CompletableDeferred

/**
 * A source that answers from [details] and [chapters], or throws [failure]. A call whose gate is set waits for it, as
 * a slow or rate limited source makes it wait; [requests] records the calls in the order they were made.
 */
internal class FakeUpdateSource : LibraryUpdateSource {
    var isInstalled = true
    var failure: Exception? = null
    var details = SourceWorkDetails(title = "Blue Period")
    var chapters = emptyList<SourceChapter>()
    var calls = 0
    var detailsGate: CompletableDeferred<Unit>? = null
    var chaptersGate: CompletableDeferred<Unit>? = null
    var detailsFailure: Exception? = null
    val requests = mutableListOf<String>()
    var name: String? = "Fake"
    var isTogether = false

    override fun isAvailable(sourceId: Long): Boolean = isInstalled

    override fun sourceName(sourceId: Long): String? = name

    override suspend fun details(key: WorkKey): SourceWorkDetails {
        calls += 1
        requests += "details"
        detailsGate?.await()
        (failure ?: detailsFailure)?.let { error -> throw error }

        return details
    }

    override suspend fun chapters(key: WorkKey): List<SourceChapter> {
        requests += "chapters"
        chaptersGate?.await()
        failure?.let { error -> throw error }

        return chapters
    }

    override suspend fun together(key: WorkKey): SourceWorkUpdate? {
        if (!isTogether) return null

        requests += "together"
        failure?.let { error -> throw error }

        return SourceWorkUpdate(details = details, chapters = chapters)
    }
}
