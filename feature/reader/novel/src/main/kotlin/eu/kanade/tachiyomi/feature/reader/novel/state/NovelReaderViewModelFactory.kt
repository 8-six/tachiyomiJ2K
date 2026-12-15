package eu.kanade.tachiyomi.feature.reader.novel.state

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.reader.shared.ReaderContentLoader
import eu.kanade.tachiyomi.feature.reader.shared.ReaderExitProgress

@Inject
class NovelReaderViewModelFactory(
    private val library: LibraryRepository,
    private val content: ReaderContentLoader,
    private val exitProgress: ReaderExitProgress,
) {
    fun create(
        key: WorkKey,
        chapterPath: String,
    ): NovelReaderViewModel =
        NovelReaderViewModel(
            key = key,
            startChapterPath = chapterPath,
            library = library,
            content = content,
            exitProgress = exitProgress,
        )
}
