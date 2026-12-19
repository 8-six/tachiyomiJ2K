package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher

/** Chapter reads and writes that act on single chapters, such as the details screen's read and bookmark marks. */
@BindingContainer
@ContributesTo(AppScope::class)
object ChapterBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideChapterRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): ChapterRepository = ChapterRepository(database = database, ioDispatcher = ioDispatcher)
}
