package eu.kanade.tachiyomi.data.reader

import eu.kanade.tachiyomi.feature.reader.shared.ChapterContentFailure
import eu.kanade.tachiyomi.network.CloudflareChallengeException
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.novel.plugins.NovelPluginException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class SourceFailuresTest {
    @Test
    fun `http 429 is a rate limit and other http errors are source errors`() {
        assertEquals(ChapterContentFailure.RATE_LIMITED, sourceFailure(HttpException(429)))
        assertEquals(ChapterContentFailure.SOURCE_ERROR, sourceFailure(HttpException(503)))
        assertEquals(
            ChapterContentFailure.RATE_LIMITED,
            sourceFailure(NovelPluginException(message = "Too many requests", status = 429)),
        )
    }

    @Test
    fun `timeouts are told apart from a missing connection`() {
        assertEquals(ChapterContentFailure.TIMEOUT, sourceFailure(SocketTimeoutException("read timed out")))
        assertEquals(ChapterContentFailure.TIMEOUT, sourceFailure(InterruptedIOException("timeout")))
        assertEquals(ChapterContentFailure.NETWORK, sourceFailure(UnknownHostException("example.org")))
        assertEquals(ChapterContentFailure.NETWORK, sourceFailure(IOException("connection reset")))
    }

    @Test
    fun `a plugin timeout is read through the exception it wraps`() =
        runTest {
            val timeout =
                try {
                    withTimeout(1) { delay(1_000) }
                    null
                } catch (e: TimeoutCancellationException) {
                    e
                }

            val plugin = NovelPluginException(message = "demo: parseChapter timed out", cause = timeout)

            assertEquals(ChapterContentFailure.TIMEOUT, sourceFailure(plugin))
        }

    @Test
    fun `plugin and extension bugs are source errors`() {
        assertEquals(ChapterContentFailure.SOURCE_ERROR, sourceFailure(IllegalStateException("plugin failure")))
        assertEquals(ChapterContentFailure.SOURCE_ERROR, sourceFailure(NovelPluginException(message = "demo failed")))
        assertEquals(
            ChapterContentFailure.NETWORK,
            sourceFailure(NovelPluginException(message = "fetch failed", cause = UnknownHostException("site"))),
        )
    }

    @Test
    fun `a failed cloudflare check and a 401 offer the webview`() {
        assertEquals(ChapterContentFailure.CLOUDFLARE, sourceFailure(CloudflareChallengeException()))
        assertEquals(
            ChapterContentFailure.CLOUDFLARE,
            sourceFailure(IllegalStateException(CloudflareChallengeException())),
        )
        assertEquals(ChapterContentFailure.LOGIN_REQUIRED, sourceFailure(HttpException(401)))
        assertEquals(
            ChapterContentFailure.LOGIN_REQUIRED,
            sourceFailure(NovelPluginException(message = "Unauthorized", status = 401)),
        )
    }
}
