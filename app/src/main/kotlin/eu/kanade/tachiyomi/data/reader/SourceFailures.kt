package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentResult
import eu.kanade.tachiyomi.network.CloudflareChallengeException
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.WebAccessIssue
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
    error.causes().firstNotNullOfOrNull(::directFailure) ?: ChapterContentFailure.SOURCE_ERROR

/**
 * The failure of a chapter whose source threw [error]. The reader has its own words for every known kind; for the
 * rest it also shows what the source said, which is all there is to go by.
 */
internal fun failedBySource(error: Throwable): ChapterContentResult.Failed {
    val reason = sourceFailure(error)

    return ChapterContentResult.Failed(
        reason = reason,
        detail = if (reason == ChapterContentFailure.SOURCE_ERROR) sourceMessage(error) else null,
    )
}

private fun sourceMessage(error: Throwable): String {
    val code =
        error.causes().firstNotNullOfOrNull { cause ->
            (cause as? HttpException)?.code ?: (cause as? NovelPluginException)?.status
        }

    val said = error.causes().map { cause -> cause.message.orEmpty().trim() }.firstOrNull(String::isNotEmpty)

    val message = if (code != null) "HTTP $code" else said ?: error.javaClass.simpleName

    return message.take(MAX_MESSAGE_LENGTH)
}

private fun Throwable.causes(): Sequence<Throwable> =
    generateSequence(this) { error -> error.cause?.takeIf { cause -> cause !== error } }.take(MAX_CAUSE_DEPTH)

private fun directFailure(error: Throwable): ChapterContentFailure? =
    when (error) {
        is CloudflareChallengeException -> ChapterContentFailure.CLOUDFLARE

        is HttpException -> httpFailure(error.code)

        is NovelPluginException -> error.status?.let(::httpFailure)

        is SocketTimeoutException, is TimeoutCancellationException -> ChapterContentFailure.TIMEOUT

        // OkHttp reports a call timeout as an InterruptedIOException whose message is "timeout".
        is InterruptedIOException -> if (error.message == "timeout") ChapterContentFailure.TIMEOUT else null

        is IOException -> ChapterContentFailure.NETWORK

        else -> null
    }

private fun httpFailure(code: Int): ChapterContentFailure =
    when {
        code == HTTP_TOO_MANY_REQUESTS -> ChapterContentFailure.RATE_LIMITED
        WebAccessIssue.ofStatus(code) == WebAccessIssue.LOGIN -> ChapterContentFailure.LOGIN_REQUIRED
        else -> ChapterContentFailure.SOURCE_ERROR
    }

private const val HTTP_TOO_MANY_REQUESTS = 429
private const val MAX_CAUSE_DEPTH = 8
private const val MAX_MESSAGE_LENGTH = 300
