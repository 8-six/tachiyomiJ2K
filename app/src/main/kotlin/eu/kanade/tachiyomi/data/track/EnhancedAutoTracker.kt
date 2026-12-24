package eu.kanade.tachiyomi.data.track

import android.util.Log
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackService
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.withNewTrackInfo
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.domain.track.LibraryTrackSync
import eu.kanade.tachiyomi.feature.tracking.state.TrackerCatalog
import eu.kanade.tachiyomi.feature.tracking.state.WorkTracking
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * J2K's `autoAddTrack`: a work added to the library from a source that a logged-in enhanced tracker knows (Komga,
 * Kavita, Suwayomi) is tracked without being asked, and its read chapters are synced both ways. It watches the
 * library, so every way of adding reaches it. The works already there when it starts are left as they are, and so
 * are the many a restore or an import brings at once: J2K does not track those. With no enhanced tracker logged in
 * the library is not watched at all.
 */
@Inject
class EnhancedAutoTracker(
    private val library: LibraryRepository,
    private val catalog: Lazy<TrackerCatalog>,
    private val tracking: WorkTracking,
    private val sync: Lazy<LibraryTrackSync>,
    private val preferences: Preferences,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            isAnyLoggedIn().collectLatest { isLogged -> if (isLogged) watchLibrary() }
        }
    }

    // Read from the stored logins, so no tracker is built just to learn that nobody signed in to one.
    private fun isAnyLoggedIn(): Flow<Boolean> =
        combine(
            ENHANCED_TRACKERS.map { id -> preferences.getStringPref(TrackPreferenceKeys.username(id)).changes() },
        ) { names -> names.any(String::isNotEmpty) }.distinctUntilChanged()

    private suspend fun watchLibrary() {
        var known: Set<WorkKey>? = null

        library.getLibraryKeysStream().collect { keys ->
            val added = known?.let { before -> keys - before }.orEmpty()

            known = keys

            // In the app's scope: logging out stops the watching, not a tracking already under way.
            if (added.size <= MAX_ADDED_AT_ONCE) added.forEach { key -> scope.launch { track(key) } }
        }
    }

    private suspend fun track(key: WorkKey) {
        val sourceClass = catalog.value.sources.className(key.sourceId) ?: return
        val linked = tracking.tracks(key).mapTo(mutableSetOf()) { track -> track.syncId }

        catalog.value.services
            .filter { service -> service.isLogged && service.id !in linked }
            .forEach { service ->
                if (service is EnhancedTrackService && service.accepts(sourceClass)) {
                    bind(key = key, service = service, enhanced = service)
                }
            }
    }

    // A tracker's server may fail in any way, and adding to the library must not fail with it.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun bind(
        key: WorkKey,
        service: TrackService,
        enhanced: EnhancedTrackService,
    ) {
        try {
            val match = enhanced.match(key.path) ?: return
            val work = tracking.work(key) ?: return
            val started = service.withNewTrackInfo(match.track, work.readInfo)

            if (tracking.link(key, service.bind(started))) sync.value.syncProgress(key)
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Cannot track the new work with ${service.name}", error)
        }
    }

    private companion object {
        const val TAG = "AutoTrack"
        const val MAX_ADDED_AT_ONCE = 5
        val ENHANCED_TRACKERS = listOf(TrackerIds.KOMGA, TrackerIds.KAVITA, TrackerIds.SUWAYOMI)
    }
}
