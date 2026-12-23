package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.feature.browse.BrowseDefaultDispatcher
import eu.kanade.tachiyomi.feature.library.LibraryDefaultDispatcher
import eu.kanade.tachiyomi.feature.manga.MangaDefaultDispatcher
import eu.kanade.tachiyomi.feature.reader.manga.MangaReaderIoDispatcher
import eu.kanade.tachiyomi.feature.reader.novel.NovelReaderIoDispatcher
import eu.kanade.tachiyomi.feature.recents.RecentsDefaultDispatcher
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

@BindingContainer
@ContributesTo(AppScope::class)
object CoroutineBindings {
    // The graph is the one place that names a real dispatcher; every class receives it through its constructor.
    @Suppress("InjectDispatcher")
    @Provides
    @IoDispatcher
    fun provideIoDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Suppress("InjectDispatcher") // Same as above.
    @Provides
    @MainDispatcher
    fun provideMainDispatcher(): CoroutineDispatcher = Dispatchers.Main

    @Suppress("InjectDispatcher") // Same as above.
    @Provides
    @DefaultDispatcher
    fun provideDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Suppress("InjectDispatcher") // Library state derivation uses the same default dispatcher.
    @Provides
    @LibraryDefaultDispatcher
    fun provideLibraryDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Suppress("InjectDispatcher") // Recents rows are grouped off the main thread like the library.
    @Provides
    @RecentsDefaultDispatcher
    fun provideRecentsDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Suppress("InjectDispatcher") // Browse sections are built off the main thread like the library.
    @Provides
    @BrowseDefaultDispatcher
    fun provideBrowseDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Suppress("InjectDispatcher") // The details page builds its chapter list off the main thread.
    @Provides
    @MangaDefaultDispatcher
    fun provideMangaDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Suppress("InjectDispatcher") // The manga reader reads its preferences off the main thread.
    @Provides
    @MangaReaderIoDispatcher
    fun provideMangaReaderDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Suppress("InjectDispatcher") // The novel reader reads and writes its preferences off the main thread.
    @Provides
    @NovelReaderIoDispatcher
    fun provideNovelReaderDispatcher(): CoroutineDispatcher = Dispatchers.IO

    @Provides
    @SingleIn(AppScope::class)
    @ApplicationScope
    fun provideApplicationScope(
        @DefaultDispatcher dispatcher: CoroutineDispatcher,
    ): CoroutineScope = CoroutineScope(SupervisorJob() + dispatcher)
}
