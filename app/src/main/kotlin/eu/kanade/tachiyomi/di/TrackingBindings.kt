package eu.kanade.tachiyomi.di

import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.BindingContainer
import dev.zacsweers.metro.ContributesTo
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.TrackingRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.EnhancedSourceSettings
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.data.track.AppTrackers
import eu.kanade.tachiyomi.data.track.PreferenceTrackStore
import eu.kanade.tachiyomi.data.track.RegistryTrackerSources
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.feature.tracking.TrackingIoDispatcher
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerLoginSessions
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.source.ConfigurableSource
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import okhttp3.Dns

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

    @Provides
    @SingleIn(AppScope::class)
    fun provideTrackerLoginSessions(
        catalog: TrackerCatalog,
        @ApplicationScope scope: CoroutineScope,
        @IoDispatcher dispatcher: CoroutineDispatcher,
    ): TrackerLoginSessions = TrackerLoginSessions(catalog = catalog, scope = scope, ioDispatcher = dispatcher)
}
