package eu.kanade.tachiyomi.di

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.data.merge.MergedCovers
import eu.kanade.tachiyomi.core.data.merge.MergedLibraryUpdateSource
import eu.kanade.tachiyomi.core.data.merge.MergedSource
import eu.kanade.tachiyomi.core.data.update.DownloadRenames
import eu.kanade.tachiyomi.core.data.update.LibraryUpdateCandidateReader
import eu.kanade.tachiyomi.core.data.update.LibraryUpdater
import eu.kanade.tachiyomi.core.data.update.SourceChapterSync
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.MARK_DUPLICATE_CHAPTER_READ_NEW
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.library.update.SourceLibraryUpdateSource
import eu.kanade.tachiyomi.domain.library.update.LibraryChapterSync
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateEngine
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSource
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import kotlinx.coroutines.CoroutineDispatcher

/**
 * The core/data side of the library update. The source reader, notifier, downloads and starter bind themselves in
 * `data.library.update`; nothing calls these providers until an update runs (the worker factory takes the runner
 * lazily).
 */
@BindingContainer
@ContributesTo(AppScope::class)
object LibraryUpdateBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideMergeRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): MergeRepository = MergeRepository(database = database, ioDispatcher = ioDispatcher)

    @Provides
    fun provideMergedCovers(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): MergedCovers = MergedCovers(database = database, ioDispatcher = ioDispatcher)

    // Members are asked through the installed sources; a merged work never needs network of its own.
    @Provides
    @SingleIn(AppScope::class)
    fun provideMergedSource(
        database: TachiDatabase,
        sources: SourceLibraryUpdateSource,
        preferences: Preferences,
        downloads: DownloadRenames,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): MergedSource =
        MergedSource(
            database = database,
            sources = sources,
            ioDispatcher = ioDispatcher,
            downloads = downloads,
            isDuplicateReadMarked = { preferences.isNewDuplicateReadMarked() },
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryUpdateSource(
        application: Application,
        sources: SourceLibraryUpdateSource,
        merged: MergedSource,
    ): LibraryUpdateSource =
        MergedLibraryUpdateSource(
            sources = sources,
            merged = merged,
            mergedName = application.getString(R.string.merged_source),
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryChapterSync(
        database: TachiDatabase,
        preferences: Preferences,
        downloads: DownloadRenames,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryChapterSync =
        SourceChapterSync(
            database = database,
            ioDispatcher = ioDispatcher,
            downloads = downloads,
            isDuplicateReadMarked = { preferences.isNewDuplicateReadMarked() },
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideLibraryUpdateEngine(
        database: TachiDatabase,
        source: LibraryUpdateSource,
        chapterSync: LibraryChapterSync,
        tracking: LibraryTrackSync,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): LibraryUpdateEngine =
        LibraryUpdater(
            source = source,
            chapterSync = chapterSync,
            candidateReader = LibraryUpdateCandidateReader(database),
            tracking = tracking,
            clock = System::currentTimeMillis,
            ioDispatcher = ioDispatcher,
        )
}

// J2K's "After fetching new chapter" choice of "Mark duplicate read chapter as read".
private fun Preferences.isNewDuplicateReadMarked(): Boolean =
    MARK_DUPLICATE_CHAPTER_READ_NEW in markDuplicateReadChapterAsRead().get()
