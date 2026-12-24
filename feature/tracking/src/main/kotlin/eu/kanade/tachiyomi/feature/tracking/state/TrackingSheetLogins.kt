package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.EnhancedTrackService
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.oauth.OAuthTracker
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withContext
import java.io.IOException

/**
 * The logins started from the tracking sheet, as Settings > Tracking does them. It reports only its own browser
 * logins, so one started in the settings is left for the settings to announce.
 */
class TrackingSheetLogins(
    private val catalog: TrackerCatalog,
    private val sessions: TrackerLoginSessions,
    private val ioDispatcher: CoroutineDispatcher,
) {
    private val pending = mutableSetOf<Int>()

    fun start(syncId: Int): TrackingLoginStart {
        val service = catalog.service(syncId) ?: return TrackingLoginStart.Done

        return when (service) {
            is OAuthTracker -> {
                try {
                    val url = checkNotNull(sessions.start(syncId))

                    pending += syncId
                    TrackingLoginStart.Browser(url)
                } catch (e: TrackerException.NotConfigured) {
                    TrackingLoginStart.Failed(TrackingMessage.Failed(service.name, e.toTrackingError()))
                }
            }

            is EnhancedTrackService -> {
                service.loginNoop()
                TrackingLoginStart.Done
            }

            else -> {
                TrackingLoginStart.Credentials
            }
        }
    }

    /** Null when the login worked. */
    suspend fun submit(
        syncId: Int,
        username: String,
        password: String,
    ): TrackingMessage? {
        val service = catalog.service(syncId) ?: return null

        return try {
            withContext(ioDispatcher) { service.login(username = username.trim(), password = password) }
            null
        } catch (e: IOException) {
            TrackingMessage.Failed(service.name, e.toTrackingError())
        }
    }

    fun outcomes(): Flow<TrackingLoginOutcome> =
        flow {
            sessions.statuses.collect { statuses ->
                pending.toList().forEach { syncId ->
                    val status = statuses[syncId]

                    if (status == TrackerLoginStatus.Finishing) {
                        emit(TrackingLoginOutcome(syncId = syncId, isFinishing = true))
                    } else if (status == TrackerLoginStatus.Done || status is TrackerLoginStatus.Failed) {
                        pending -= syncId
                        sessions.acknowledge(syncId)
                        emit(outcome(syncId = syncId, status = status))
                    }
                }
            }
        }

    private fun outcome(
        syncId: Int,
        status: TrackerLoginStatus,
    ): TrackingLoginOutcome =
        TrackingLoginOutcome(
            syncId = syncId,
            isFinishing = false,
            failure =
                (status as? TrackerLoginStatus.Failed)?.let { failed ->
                    TrackingMessage.Failed(catalog.service(syncId)?.name.orEmpty(), failed.error)
                },
        )
}
