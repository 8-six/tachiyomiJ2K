package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.TimeoutCancellationException

/** Extension code that does not fit this app, such as a class it misses or one that fails as it is first used. */
class BrokenExtensionException(
    cause: Throwable,
) : IllegalStateException(generateSequence(cause) { it.cause }.last().message, cause)

/**
 * Runs a call into extension code. An error that is a fault of that one extension becomes an exception that the caller
 * handles as any failed request, not the end of the app.
 */
@Suppress("TooGenericExceptionCaught") // Everything that is not the extension's fault is thrown again as it came.
inline fun <T> extensionCall(block: () -> T): T =
    try {
        block()
    } catch (error: Throwable) {
        throw if (error.isExtensionFault()) BrokenExtensionException(error) else error
    }

// A timeout the extension set for itself is a cancellation too: passed on, it would end the caller without a word.
@PublishedApi
internal fun Throwable.isExtensionFault(): Boolean =
    this is LinkageError ||
        this is NotImplementedError ||
        this is StackOverflowError ||
        this is TimeoutCancellationException
