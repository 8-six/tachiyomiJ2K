package eu.kanade.tachiyomi.updater

import java.io.IOException

/** The downloaded file is not the one the release lists in its `SHA256SUMS`. */
class AppUpdateVerificationException(
    message: String,
) : IOException(message)
