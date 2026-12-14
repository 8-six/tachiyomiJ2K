package eu.kanade.tachiyomi.extension

import java.io.IOException

/** The response is not a usable index. An [IOException], so a caller that tolerates a failed fetch tolerates this. */
class ExtensionIndexException(
    message: String,
    cause: Throwable? = null,
) : IOException(message, cause)
