package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.core.data.StatisticsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.data.stats.AppStatsEnvironment
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.more.state.StatsEnvironment
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import kotlinx.coroutines.CoroutineDispatcher

/** What the Statistics screen of :feature:more reads. */
@BindingContainer
@ContributesTo(AppScope::class)
object StatsBindings {
    @Provides
    fun provideStatisticsRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): StatisticsRepository = StatisticsRepository(database = database, ioDispatcher = ioDispatcher)

    @Provides
    fun provideStatsEnvironment(
        registry: SourceRegistry,
        trackers: TrackerCatalog,
    ): StatsEnvironment = AppStatsEnvironment(registry = registry, trackers = trackers)
}
