package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.update.LibraryUpdateCandidateReader
import eu.kanade.tachiyomi.core.data.update.LibraryUpdater
import eu.kanade.tachiyomi.core.data.update.SourceChapterSync
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.data.reader.LocalReaderContent
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateEngine
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.source.local.LocalRoots
import kotlinx.coroutines.CoroutineDispatcher

/**
 * The core/data side of the library update. The source reader, notifier, downloads and starter bind themselves in
 * `data.library.update`; nothing calls these providers until an update runs (the worker factory takes the runner
 * lazily).
 */
@BindingContainer
@ContributesTo(AppScope::class)
object LibraryUpdateBindings {
    /** The folders the local source reads, the same ones the reader opens local chapters from. */
    @Provides
    fun provideLocalRoots(application: Application): LocalRoots =
        LocalRoots { LocalReaderContent.localDirectories(application = application) }

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryChapterSync(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryChapterSync = SourceChapterSync(database = database, ioDispatcher = ioDispatcher)

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryUpdateEngine(
        database: TachiDatabase,
        source: LibraryUpdateSource,
        chapterSync: LibraryChapterSync,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryUpdateEngine =
        LibraryUpdater(
            source = source,
            chapterSync = chapterSync,
            candidateReader = LibraryUpdateCandidateReader(database),
            clock = System::currentTimeMillis,
            ioDispatcher = ioDispatcher,
        )
}
