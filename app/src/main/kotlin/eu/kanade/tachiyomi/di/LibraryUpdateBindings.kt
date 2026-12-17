package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateEngine

/**
 * The core/data side of the library update. The source reader, notifier, downloads and starter bind themselves in
 * `data.library.update`; nothing calls these providers until an update runs (the worker factory takes the runner
 * lazily).
 */
@BindingContainer
@ContributesTo(AppScope::class)
object LibraryUpdateBindings {
    // B5 integration: construct the core/data LibraryChapterSync here (TachiDatabase and @IoDispatcher).
    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryChapterSync(): LibraryChapterSync = error("B5 integration: LibraryChapterSync is not wired yet")

    // B5 integration: construct the core/data LibraryUpdateEngine here (its repository, LibraryUpdateSource,
    // LibraryChapterSync and @IoDispatcher are all in the graph).
    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryUpdateEngine(): LibraryUpdateEngine =
        error("B5 integration: LibraryUpdateEngine is not wired yet")
}
