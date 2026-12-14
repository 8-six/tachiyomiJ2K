package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.withTimeoutOrNull
import kotlin.time.Duration

/**
 * Returns what [awaitResult] returns, or [InstallFailure.ConfirmationTimeout] after [timeout]. Cancellation of the
 * caller propagates instead of turning into a timeout.
 */
internal suspend fun awaitConfirmationOrTimeout(
    timeout: Duration,
    awaitResult: suspend () -> InstallFailure?,
): InstallFailure? {
    // Result keeps a completed install with a null failure distinct from the null that a timeout returns.
    val completed =
        withTimeoutOrNull(timeout) { Result.success(awaitResult()) }
            ?: return InstallFailure.ConfirmationTimeout

    return completed.getOrThrow()
}
