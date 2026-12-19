package eu.kanade.tachiyomi.feature.reader.manga.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.domain.WorkKey

@Inject
class MangaReaderViewModelFactory(
    private val services: MangaReaderServices,
) {
    fun create(
        key: WorkKey,
        chapterPath: String,
    ): MangaReaderViewModel = MangaReaderViewModel(key = key, startChapterPath = chapterPath, services = services)
}
