package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.StatisticsRepository
import eu.kanade.tachiyomi.core.data.stats.StatsDetailsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.download.DownloadIndexStore
import eu.kanade.tachiyomi.data.stats.AppStatsEnvironment
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.more.MoreDefaultDispatcher
import eu.kanade.tachiyomi.feature.more.state.StatsEnvironment
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers

/** What the Statistics screens of :feature:more read. */
@BindingContainer
@ContributesTo(AppScope::class)
object StatsBindings {
    @Suppress("InjectDispatcher") // Statistics grouping runs off the main thread like the library.
    @Provides
    @MoreDefaultDispatcher
    fun provideMoreDefaultDispatcher(): CoroutineDispatcher = Dispatchers.Default

    @Provides
    fun provideStatisticsRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): StatisticsRepository = StatisticsRepository(database = database, ioDispatcher = ioDispatcher)

    @Provides
    fun provideStatsDetailsRepository(
        database: TachiDatabase,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): StatsDetailsRepository = StatsDetailsRepository(database = database, ioDispatcher = ioDispatcher)

    @Provides
    fun provideStatsEnvironment(
        registry: SourceRegistry,
        trackers: TrackerCatalog,
        downloads: DownloadIndexStore,
        library: LibraryRepository,
        @IoDispatcher ioDispatcher: CoroutineDispatcher,
    ): StatsEnvironment =
        AppStatsEnvironment(
            registry = registry,
            trackers = trackers,
            downloads = downloads,
            library = library,
            ioDispatcher = ioDispatcher,
        )
}
