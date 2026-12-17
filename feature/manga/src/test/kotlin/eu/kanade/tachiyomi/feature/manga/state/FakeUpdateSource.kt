package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.SourceChapter
import eu.kanade.tachiyomi.domain.library.update.SourceWorkDetails

/** A source that answers from [details] and [chapters], or throws [failure]. */
internal class FakeUpdateSource : LibraryUpdateSource {
    var isInstalled = true
    var failure: Exception? = null
    var details = SourceWorkDetails(title = "Blue Period")
    var chapters = emptyList<SourceChapter>()
    var calls = 0
    var name: String? = "Fake"

    override fun isAvailable(sourceId: Long): Boolean = isInstalled

    override fun sourceName(sourceId: Long): String? = name

    override suspend fun details(key: WorkKey): SourceWorkDetails {
        calls += 1
        failure?.let { error -> throw error }

        return details
    }

    override suspend fun chapters(key: WorkKey): List<SourceChapter> = chapters
}
