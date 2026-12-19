package eu.kanade.tachiyomi.feature.reader.novel.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey

@Inject
class NovelReaderViewModelFactory(
    private val services: NovelReaderServices,
) {
    fun create(
        key: WorkKey,
        chapterPath: String,
    ): NovelReaderViewModel = NovelReaderViewModel(key = key, startChapterPath = chapterPath, services = services)
}
