package eu.kanade.tachiyomi.extension

/** Extension code that does not fit this app, such as a class it misses or one that fails as it is first used. */
class BrokenExtensionException(
    cause: Throwable,
) : IllegalStateException(generateSequence(cause) { it.cause }.last().message, cause)

/**
 * Runs a call into extension code. A [LinkageError] in it is a fault of that one extension, so it becomes an exception
 * that the caller handles as any failed request, not the end of the app.
 */
inline fun <T> extensionCall(block: () -> T): T =
    try {
        block()
    } catch (error: LinkageError) {
        throw BrokenExtensionException(error)
    }
