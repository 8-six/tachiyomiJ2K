package eu.kanade.tachiyomi.updater

import java.io.IOException

/** GitHub refuses the check for now: it limits how often an address may ask without signing in. */
class AppUpdateRateLimitedException(
    message: String,
) : IOException(message)
