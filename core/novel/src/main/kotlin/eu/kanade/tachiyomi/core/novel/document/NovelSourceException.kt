package eu.kanade.tachiyomi.core.novel.document

/** A chapter source failure that sources map from their own errors, such as plugin or HTTP errors. */
@Suppress("MissingStackTraceRecoverable") // The recovery interface is not on the classpath; reason and status are data.
class NovelSourceException(
    val reason: Reason,
    val status: Int? = null,
    message: String? = null,
    cause: Throwable? = null,
) : Exception(message, cause) {
    enum class Reason { CHALLENGE, AUTHENTICATION, NOT_FOUND, OTHER }
}
