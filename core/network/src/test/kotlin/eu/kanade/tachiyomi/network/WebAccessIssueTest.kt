package eu.kanade.tachiyomi.network

import android.webkit.CookieManager
import okhttp3.Cookie
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.io.IOException

@RunWith(RobolectricTestRunner::class)
class WebAccessIssueTest {
    @Suppress("MissingUseCall") // The response owns and closes the body when the caller closes it with use.
    private fun response(
        code: Int,
        headers: Map<String, String> = emptyMap(),
        body: String = "",
    ): Response =
        Response
            .Builder()
            .request(Request.Builder().url(SITE).build())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("status")
            .apply { headers.forEach { (name, value) -> header(name, value) } }
            .body(body.toResponseBody())
            .build()

    private fun isChallenge(
        code: Int,
        headers: Map<String, String> = emptyMap(),
        body: String = "",
    ): Boolean =
        response(code = code, headers = headers, body = body).use { response ->
            isCloudflareChallenge(response)
        }

    @Test
    fun `a 403 or 503 from cloudflare is a challenge`() {
        assertTrue(isChallenge(code = 403, headers = mapOf("Server" to "cloudflare")))
        assertTrue(isChallenge(code = 503, headers = mapOf("Server" to "cloudflare-nginx")))
        assertTrue(isChallenge(code = 403, headers = mapOf("cf-mitigated" to "challenge")))
        assertTrue(
            isChallenge(
                code = 403,
                headers = mapOf("Server" to "cloudflare"),
                body = "<html><title>Just a moment...</title></html>",
            ),
        )
    }

    @Test
    fun `an origin block page behind cloudflare is not a challenge`() {
        val originBlock =
            "<!DOCTYPE html>" +
                "<html lang='pt-BR'><head><title>Bot Verification</title></head>" +
                "<body><h1>Bot Verification</h1>" +
                "<script src='https://static.cloudflareinsights.com/beacon.min.js'></script></body></html>"

        assertFalse(isChallenge(code = 403, headers = mapOf("Server" to "cloudflare"), body = originBlock))
        assertFalse(
            isChallenge(
                code = 403,
                headers = mapOf("Server" to "cloudflare"),
                body = "<html><body>Access denied</body></html>",
            ),
        )
    }

    @Test
    fun `other answers are not a challenge`() {
        assertFalse(isChallenge(code = 403))
        assertFalse(isChallenge(code = 503, headers = mapOf("Server" to "nginx")))
        assertFalse(isChallenge(code = 200, headers = mapOf("Server" to "cloudflare")))
        assertFalse(isChallenge(code = 404, headers = mapOf("cf-mitigated" to "challenge")))
    }

    @Test
    fun `a failed challenge and a 401 map to the webview issues, wrapped or not`() {
        assertEquals(WebAccessIssue.CLOUDFLARE, WebAccessIssue.from(CloudflareChallengeException()))
        assertEquals(
            WebAccessIssue.CLOUDFLARE,
            WebAccessIssue.from(IllegalStateException(CloudflareChallengeException())),
        )
        assertEquals(WebAccessIssue.LOGIN, WebAccessIssue.from(HttpException(401)))
        assertEquals(WebAccessIssue.LOGIN, WebAccessIssue.ofStatus(401))
    }

    @Test
    fun `plain network and http errors need no webview`() {
        assertNull(WebAccessIssue.from(IOException("reset")))
        assertNull(WebAccessIssue.from(HttpException(403)))
        assertNull(WebAccessIssue.from(HttpException(500)))
        assertNull(WebAccessIssue.ofStatus(429))
    }

    @Test
    fun `cookies the webview stores reach okhttp through the app jar and back`() {
        val jar = AndroidCookieJar()

        jar.removeAll()
        val url = SITE.toHttpUrl()

        CookieManager.getInstance().setCookie(SITE, "cf_clearance=fromwebview")
        assertEquals(listOf("cf_clearance"), jar.loadForRequest(url).map { cookie -> cookie.name })

        jar.saveFromResponse(
            url,
            listOf(
                Cookie
                    .Builder()
                    .name("session")
                    .value("x")
                    .domain("example.org")
                    .build(),
            ),
        )
        assertTrue(
            CookieManager
                .getInstance()
                .getCookie(SITE)
                .orEmpty()
                .contains("session="),
        )
    }

    private companion object {
        const val SITE = "https://example.org/"
    }
}
