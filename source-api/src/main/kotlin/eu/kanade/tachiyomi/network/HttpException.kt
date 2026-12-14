package eu.kanade.tachiyomi.network

@Suppress("MissingStackTraceRecoverable") // The public code field is part of the extension ABI.
class HttpException(
    val code: Int,
) : IllegalStateException("HTTP error $code")
