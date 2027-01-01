package eu.kanade.tachiyomi.di

import android.app.Application
import androidx.work.WorkManager
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.TrackMetadataSync
import eu.kanade.tachiyomi.core.track.metadata.trackerOrder
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestionsCache
import eu.kanade.tachiyomi.core.track.suggest.TrackSuggestionsRepository
import eu.kanade.tachiyomi.core.track.sync.TrackSyncer
import eu.kanade.tachiyomi.core.track.sync.TrackedWorks
import eu.kanade.tachiyomi.data.download.DownloadNetworkStatus
import eu.kanade.tachiyomi.data.entry.CachedEntryMetadata
import eu.kanade.tachiyomi.data.entry.CoverChoicePrefetch
import eu.kanade.tachiyomi.data.entry.CoverShrinker
import eu.kanade.tachiyomi.data.entry.TrackerEntryMetadata
import eu.kanade.tachiyomi.data.track.AppTrackRefresher
import eu.kanade.tachiyomi.data.track.AppTrackers
import eu.kanade.tachiyomi.data.track.MetadataLibraryTrackSync
import eu.kanade.tachiyomi.data.track.MetadataTrackLinkListener
import eu.kanade.tachiyomi.data.track.PreferenceTrackStore
import eu.kanade.tachiyomi.data.track.PreferenceTrackSyncConditions
import eu.kanade.tachiyomi.data.track.RegistryTrackerSources
import eu.kanade.tachiyomi.data.track.WorkTrackBacklog
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.domain.track.TrackProgressSync
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.browse.state.BrowseSources
import eu.kanade.tachiyomi.feature.manga.state.EntryMetadata
import eu.kanade.tachiyomi.feature.tracking.TrackingIoDispatcher
import eu.kanade.tachiyomi.feature.tracking.state.TrackLinkListener
import eu.kanade.tachiyomi.feature.tracking.state.TrackRefresher
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsPreferences
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginSessions
import eu.kanade.tachiyomi.feature.tracking.state.mangaBakaOptions
import eu.kanade.tachiyomi.feature.tracking.state.metadataOptions
import eu.kanade.tachiyomi.feature.tracking.state.metadataSettings
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.ConfigurableSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import okhttp3.Dns

private const val SUGGESTIONS_CACHE = "manga_suggestions"
private const val THUMBNAIL_WIDTH_PX = 300
private const val THUMBNAIL_HEIGHT_PX = 450

@BindingContainer
@ContributesTo(AppScope::class)
@Suppress("TooManyFunctions") // One provider per tracking collaborator of the graph.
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

        val details = TrackerDetailsPreferences(preferences)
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
                options =
                    AppTrackers.Options(
                        metadata = { details.read().metadataOptions() },
                        mangaBaka = { details.read().mangaBakaOptions() },
                    ),
            )

        // The sheet lists trackers in the order details are taken from them (tracker details > Trackers used).
        return TrackerCatalog(
            services = services,
            sources = RegistryTrackerSources(registry),
            order = { details.read().metadataSettings().trackerOrder },
        )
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

    // One sync for the app, so the anonymous trackers' title matches are cached once.
    @Provides
    @SingleIn(AppScope::class)
    @Suppress("LongParameterList") // The sync's collaborators, each from the graph.
    fun provideTrackMetadataSync(
        catalog: TrackerCatalog,
        preferences: Preferences,
        library: LibraryRepository,
        tracking: TrackingRepository,
        editing: LibraryEditingRepository,
        network: NetworkHelper,
    ): TrackMetadataSync {
        val details = TrackerDetailsPreferences(preferences)

        return TrackMetadataSync(
            trackers = catalog.services,
            library = library,
            tracking = tracking,
            custom = editing.custom,
            client = network.client,
            settings = { details.read().metadataSettings() },
            shrinkCover = CoverShrinker::shrink,
        )
    }

    @Provides
    @SingleIn(AppScope::class)
    fun provideEntryMetadata(
        metadata: TrackMetadataSync,
        tracking: LibraryTrackSync,
        @IoDispatcher dispatcher: CoroutineDispatcher,
        network: NetworkHelper,
        preferences: Preferences,
    ): EntryMetadata {
        val details = TrackerDetailsPreferences(preferences)

        return CachedEntryMetadata(
            delegate =
                TrackerEntryMetadata(
                    metadata = metadata,
                    tracking = tracking,
                    ioDispatcher = dispatcher,
                    client = network.client,
                    coverLanguages = {
                        details.read().mangaBakaOptions().coverLanguages -
                            MangaBakaMetadataOptions.LANGUAGE_ORIGINAL
                    },
                ),
            clock = System::currentTimeMillis,
        )
    }

    @Provides
    fun provideCoverChoicePrefetch(
        application: Application,
        metadata: EntryMetadata,
        preferences: Preferences,
        network: DownloadNetworkStatus,
    ): CoverChoicePrefetch =
        CoverChoicePrefetch(metadata = metadata, preferences = preferences, network = network) { url ->
            // Into the disk cache only, at the size the editor shows them.
            val request =
                ImageRequest
                    .Builder(application)
                    .data(url)
                    .size(width = THUMBNAIL_WIDTH_PX, height = THUMBNAIL_HEIGHT_PX)
                    .memoryCachePolicy(CachePolicy.DISABLED)
                    .build()

            application.imageLoader.execute(request)
        }

    @Provides
    fun provideTrackLinkListener(
        metadata: TrackMetadataSync,
        @ApplicationScope scope: CoroutineScope,
    ): TrackLinkListener = MetadataTrackLinkListener(metadata = metadata, scope = scope)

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
    fun provideTrackRefresher(
        syncer: TrackSyncer,
        metadata: TrackMetadataSync,
        preferences: Preferences,
        network: DownloadNetworkStatus,
        sources: BrowseSources,
    ): TrackRefresher =
        AppTrackRefresher(
            syncer = syncer,
            metadata = metadata,
            conditions = PreferenceTrackSyncConditions(preferences = preferences, network = network, sources = sources),
        )

    @Provides
    fun provideTrackProgressSync(syncer: TrackSyncer): TrackProgressSync = syncer

    @Provides
    fun provideLibraryTrackSync(
        syncer: TrackSyncer,
        metadata: TrackMetadataSync,
    ): LibraryTrackSync = MetadataLibraryTrackSync(tracking = syncer, metadata = metadata)
}
