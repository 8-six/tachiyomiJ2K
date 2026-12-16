@file:Suppress(
    "MissingStackTraceRecoverable", // Callers branch on syncId and code; a recovered copy without them adds nothing.
)

package eu.kanade.tachiyomi.core.track

import java.io.IOException

/**
 * A tracker call that failed. Messages name the tracker and the HTTP status only: never a token, a
 * password, a header or a response body, so they are safe to log and to show.
 */
sealed class TrackerException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause) {
    abstract val syncId: Int

    /** The tracker rejected the stored credentials (HTTP 401) or there are none; the user has to log in again. */
    class Unauthorized(
        override val syncId: Int,
    ) : TrackerException("Tracker $syncId rejected the credentials")

    /** Any other HTTP status that isn't a success. */
    class Http(
        override val syncId: Int,
        val code: Int,
    ) : TrackerException("Tracker $syncId answered HTTP $code")

    /** The response could not be read, or was larger than the trackers ever answer. */
    class InvalidResponse(
        override val syncId: Int,
        cause: Throwable? = null,
    ) : TrackerException("Tracker $syncId sent a response that could not be read", cause)

    /** The work is not in the user's list on the tracker. */
    class NotFound(
        override val syncId: Int,
    ) : TrackerException("Tracker $syncId has no entry for this work")

    /** OAuth was refused, or its redirect didn't match the request (state, redirect or missing code). */
    class OAuthFailed(
        override val syncId: Int,
        reason: String,
    ) : TrackerException("Tracker $syncId login failed: $reason")

    /** The app was built without the client credentials this tracker needs. */
    class NotConfigured(
        override val syncId: Int,
    ) : TrackerException("Tracker $syncId has no client credentials in this build")
}
