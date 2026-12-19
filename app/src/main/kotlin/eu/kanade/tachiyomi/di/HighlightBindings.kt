package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.HighlightRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import kotlinx.coroutines.CoroutineDispatcher

/** The novel highlights and notes that the novel reader saves and lists. */
@BindingContainer
@ContributesTo(AppScope::class)
object HighlightBindings {
    @Provides
    @SingleIn(AppScope::class)
    fun provideHighlightRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): HighlightRepository = HighlightRepository(database = database, ioDispatcher = ioDispatcher)
}
