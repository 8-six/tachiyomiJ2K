package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import kotlinx.coroutines.TimeoutCancellationException
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException

/**
 * What kind of failure a source or plugin call threw, so the reader can say what went wrong. The cause chain is read
 * because plugins and OkHttp wrap the original error.
 */
internal fun sourceFailure(error: Throwable): ChapterContentFailure =
    generateSequence(error) { it.cause?.takeIf { cause -> cause !== it } }
        .take(MAX_CAUSE_DEPTH)
        .firstNotNullOfOrNull(::directFailure)
        ?: ChapterContentFailure.SOURCE_ERROR

private fun directFailure(error: Throwable): ChapterContentFailure? =
    when (error) {
        is HttpException -> httpFailure(error.code)

        is NovelPluginException -> error.status?.let(::httpFailure)

        is SocketTimeoutException, is TimeoutCancellationException -> ChapterContentFailure.TIMEOUT

        // OkHttp reports a call timeout as an InterruptedIOException whose message is "timeout".
        is InterruptedIOException -> if (error.message == "timeout") ChapterContentFailure.TIMEOUT else null

        is IOException -> ChapterContentFailure.NETWORK

        else -> null
    }

private fun httpFailure(code: Int): ChapterContentFailure =
    if (code == HTTP_TOO_MANY_REQUESTS) ChapterContentFailure.RATE_LIMITED else ChapterContentFailure.SOURCE_ERROR

private const val HTTP_TOO_MANY_REQUESTS = 429
private const val MAX_CAUSE_DEPTH = 8
