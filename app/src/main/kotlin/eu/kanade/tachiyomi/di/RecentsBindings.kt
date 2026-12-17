package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher

/** The reading history and Recents repositories the Recents, History and Updates tabs read. */
@BindingContainer
@ContributesTo(AppScope::class)
object RecentsBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideHistoryRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): HistoryRepository = HistoryRepository(database = database, ioDispatcher = ioDispatcher)

    @Provides
    @SingleIn(AppScope::class)
    fun provideRecentsRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): RecentsRepository = RecentsRepository(database = database, ioDispatcher = ioDispatcher)
}
