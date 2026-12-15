package eu.kanade.tachiyomi.feature.reader.manga

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderViewModelFactory

@ContributesTo(AppScope::class)
interface MangaReaderGraph {
    val mangaReaderViewModelFactory: MangaReaderViewModelFactory
}
