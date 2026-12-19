package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.core.domain.WorkKey

internal class FakeEntryLinks : EntryLinks {
    var workUrl: String? = "https://example.org/blue"
    val chapterUrls = mutableMapOf<String, String>()

    override suspend fun workUrl(key: WorkKey): String? = workUrl

    override suspend fun chapterUrl(
        key: WorkKey,
        chapter: EntryLinkChapter,
    ): String? = chapterUrls[chapter.path]
}
