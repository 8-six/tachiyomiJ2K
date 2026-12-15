package eu.kanade.tachiyomi.feature.reader.novel

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesTo
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelReaderViewModelFactory

@ContributesTo(AppScope::class)
interface NovelReaderGraph {
    val novelReaderViewModelFactory: NovelReaderViewModelFactory
}
