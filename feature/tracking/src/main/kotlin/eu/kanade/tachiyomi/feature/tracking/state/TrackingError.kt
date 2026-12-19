package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackerException
import java.io.IOException

/** Why a tracker call failed, in the terms the user can act on. */
enum class TrackingError {
    NETWORK,
    UNAUTHORIZED,
    NOT_CONFIGURED,
    NOT_FOUND,
    LOGIN_FAILED,
    LOGIN_EXPIRED,
    SERVICE,
}

internal fun IOException.toTrackingError(): TrackingError =
    when (this) {
        is TrackerException.Unauthorized -> TrackingError.UNAUTHORIZED
        is TrackerException.NotConfigured -> TrackingError.NOT_CONFIGURED
        is TrackerException.NotFound -> TrackingError.NOT_FOUND
        is TrackerException.OAuthFailed -> TrackingError.LOGIN_FAILED
        is TrackerException.Http, is TrackerException.InvalidResponse -> TrackingError.SERVICE
        else -> TrackingError.NETWORK
    }
