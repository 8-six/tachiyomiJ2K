package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.work.WorkManager
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestionsCache
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestionsRepository
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer
import eu.kanade.tachiyomi.core.track.sync.TrackedWorks
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.data.track.AppTrackers
import eu.kanade.tachiyomi.data.track.PreferenceTrackStore
import eu.kanade.tachiyomi.data.track.PreferenceTrackSyncConditions
import eu.kanade.tachiyomi.data.track.RegistryTrackerSources
import eu.kanade.tachiyomi.data.track.WorkTrackBacklog
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.feature.tracking.TrackingIoDispatcher
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginSessions
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.ConfigurableSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import okhttp3.Dns

private const val SUGGESTIONS_CACHE = "manga_suggestions"

@BindingContainer
@ContributesTo(AppScope::class)
object TrackingBindings {
    @Provides
    @TrackingIoDispatcher
    fun provideTrackingIoDispatcher(
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ): CoroutineDispatcher = dispatcher

    @Provides
    @SingleIn(AppScope::class)
    fun provideTrackingRepository(
        database: TachiDatabase,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ): TrackingRepository = TrackingRepository(database, dispatcher)

    // One set of trackers for the app, so a login or logout reaches every screen at once.
    @Provides
    @SingleIn(AppScope::class)
    fun provideTrackerCatalog(
        preferences: Preferences,
        network: NetworkHelper,
        registry: SourceRegistry,
    ): TrackerCatalog {
        val sourceSettings =
            EnhancedSourceSettings { sourceId, key ->
                (registry.get(sourceId) as? ConfigurableSource)?.run { getSourcePreferences().getString(key, null) }
            }

        val services =
            AppTrackers.create(
                credentials = TrackCredentials(PreferenceTrackStore(preferences)),
                client = network.client,
                localClient =
                    network.client
                        .newBuilder()
                        .dns(Dns.SYSTEM)
                        .build(),
                sourceSettings = sourceSettings,
            )

        return TrackerCatalog(services = services, sources = RegistryTrackerSources(registry))
    }

    // One cache of the trackers' suggestions for the app; its answers last three days on disk.
    @Provides
    @SingleIn(AppScope::class)
    fun provideTrackSuggestions(
        application: Application,
        catalog: TrackerCatalog,
        tracking: TrackingRepository,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ): TrackSuggestionsRepository =
        TrackSuggestionsRepository(
            services = catalog.services,
            tracking = tracking,
            cache = TrackSuggestionsCache(application.cacheDir.toPath().resolve(SUGGESTIONS_CACHE)),
            ioDispatcher = dispatcher,
        )

    @Provides
    @SingleIn(AppScope::class)
    fun provideTrackerLoginSessions(
        catalog: TrackerCatalog,
        @ApplicationScope scope: CoroutineScope,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ): TrackerLoginSessions = TrackerLoginSessions(catalog = catalog, scope = scope, ioDispatcher = dispatcher)

    // One syncer for the app, so a reader's update, a mark from the list and a library update share its lock.
    @Provides
    @SingleIn(AppScope::class)
    @Suppress("LongParameterList") // The syncer's collaborators, each from the graph.
    fun provideTrackSyncer(
        application: Application,
        catalog: TrackerCatalog,
        preferences: Preferences,
        network: DownloadNetworkStatus,
        sources: BrowseSources,
        library: LibraryRepository,
        chapters: ChapterRepository,
        tracking: TrackingRepository,
        @ApplicationScope scope: CoroutineScope,
    ): TrackSyncer =
        TrackSyncer(
            trackers = catalog.services,
            works = TrackedWorks(library = library, chapters = chapters, tracking = tracking),
            conditions = PreferenceTrackSyncConditions(preferences = preferences, network = network, sources = sources),
            backlog =
                WorkTrackBacklog(
                    preferences = preferences,
                    workManager = { WorkManager.getInstance(application) },
                ),
            scope = scope,
        )

    @Provides
    fun provideTrackProgressSync(syncer: TrackSyncer): TrackProgressSync = syncer

    @Provides
    fun provideLibraryTrackSync(syncer: TrackSyncer): LibraryTrackSync = syncer
}
