package eu.kanade.tachiyomi.core.track.bangumi

import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.FAKE_REFRESH_TOKEN
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.USERNAME
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.USER_AGENT
import eu.kanade.tachiyomi.core.track.bangumi.BangumiTestEnvironment.Companion.form
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class BangumiLoginTest {
    private val env = BangumiTestEnvironment()

    private val bangumi = env.bangumi

    private val request = OAuthRequest(state = "test-state", codeVerifier = "test-verifier")

    @AfterEach
    fun tearDown() {
        env.close()
    }

    @Test
    fun `the authorization url asks for a code with the client id, J2K's redirect and the state`() {
        val url = bangumi.authorizationUrl(request).toHttpUrl()

        assertEquals(
            "https://bgm.tv/oauth/authorize",
            url
                .newBuilder()
                .query(null)
                .build()
                .toString(),
        )
        assertEquals("test-client", url.queryParameter("client_id"))
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("tachiyomij2k://bangumi-auth", url.queryParameter("redirect_uri"))
        assertEquals("test-state", url.queryParameter("state"))
        assertEquals("tachiyomij2k://bangumi-auth", bangumi.redirectUri)
    }

    @Test
    fun `login exchanges the code, stores the token and saves the username`() =
        runTest {
            env.enqueueFixture("token.json")
            env.enqueueFixture("me.json")

            bangumi.completeLogin(redirect = "tachiyomij2k://bangumi-auth?code=auth-code&state=test-state", request)

            val exchange = env.takeRequest()

            assertEquals("POST", exchange.method)
            assertEquals("/oauth/access_token", exchange.url.encodedPath)
            assertEquals(
                mapOf(
                    "grant_type" to "authorization_code",
                    "client_id" to "test-client",
                    "client_secret" to "test-secret",
                    "code" to "auth-code",
                    "redirect_uri" to "tachiyomij2k://bangumi-auth",
                ),
                exchange.form(),
            )
            assertNull(exchange.headers["Authorization"])

            val me = env.takeRequest()

            assertEquals("/v0/me", me.url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", me.headers["Authorization"])
            assertEquals(USER_AGENT, me.headers["User-Agent"])

            assertTrue(bangumi.isLogged)
            assertEquals(USERNAME, bangumi.username)

            val stored = checkNotNull(bangumi.restoreToken())

            assertEquals(FAKE_TOKEN, stored.accessToken)
            assertEquals(FAKE_REFRESH_TOKEN, stored.refreshToken)
        }

    @Test
    fun `a redirect with another state is refused before any request`() =
        runTest {
            val error =
                assertThrows<TrackerException.OAuthFailed> {
                    bangumi.completeLogin(redirect = "tachiyomij2k://bangumi-auth?code=auth-code&state=forged", request)
                }

            assertEquals(TrackerIds.BANGUMI, error.syncId)
            assertEquals(0, env.server.requestCount)
            assertFalse(bangumi.isLogged)
        }

    @Test
    fun `a redirect without a code is refused`() =
        runTest {
            assertThrows<TrackerException.OAuthFailed> {
                bangumi.completeLogin(redirect = "tachiyomij2k://bangumi-auth?state=test-state", request)
            }

            assertEquals(0, env.server.requestCount)
        }

    @Test
    fun `a build without client credentials can't log in`() =
        runTest {
            BangumiTestEnvironment(OAuthClient(clientId = "", clientSecret = "")).use { unconfigured ->
                assertThrows<TrackerException.NotConfigured> { unconfigured.bangumi.authorizationUrl(request) }
                assertThrows<TrackerException.NotConfigured> { unconfigured.bangumi.login(code = "auth-code") }
                assertEquals(0, unconfigured.server.requestCount)
            }
        }

    @Test
    fun `a failed login logs out`() =
        runTest {
            env.logIn()
            env.enqueueFixture("token.json")
            env.enqueue(body = "{}", code = 401)

            assertThrows<TrackerException.Unauthorized> { bangumi.login(username = "", password = "auth-code") }

            assertFalse(bangumi.isLogged)
            assertEquals("", env.storedToken)
            assertNull(bangumi.restoreToken())
        }

    @Test
    fun `an expired token is refreshed before the request`() =
        runTest {
            env.logIn(createdAt = 0)
            env.enqueueFixture("token_refreshed.json")
            env.enqueueFixture("search.json")

            bangumi.search("进击的巨人")

            val refresh = env.takeRequest()

            assertEquals("/oauth/access_token", refresh.url.encodedPath)
            assertEquals(
                mapOf(
                    "grant_type" to "refresh_token",
                    "client_id" to "test-client",
                    "client_secret" to "test-secret",
                    "refresh_token" to FAKE_REFRESH_TOKEN,
                    "redirect_uri" to "tachiyomij2k://bangumi-auth",
                ),
                refresh.form(),
            )

            assertEquals("Bearer fake-token-refreshed", env.takeRequest().headers["Authorization"])

            val stored = checkNotNull(bangumi.restoreToken())

            assertEquals("fake-token-refreshed", stored.accessToken)
            assertTrue(stored.createdAt > 0)
        }

    @Test
    fun `a refused refresh goes on with the old token`() =
        runTest {
            env.logIn(createdAt = 0)
            env.enqueue(body = """{"error":"invalid_grant"}""", code = 400)
            env.enqueueFixture("search.json")

            bangumi.search("进击的巨人")

            assertEquals("/oauth/access_token", env.takeRequest().url.encodedPath)
            assertEquals("Bearer $FAKE_TOKEN", env.takeRequest().headers["Authorization"])
        }

    @Test
    fun `a refresh answer that doesn't decode is an invalid response`() =
        runTest {
            env.logIn(createdAt = 0)
            env.enqueue(body = """{"access_token":""")

            assertThrows<TrackerException.InvalidResponse> { bangumi.search("进击的巨人") }
        }

    @Test
    fun `calls without a login are unauthorized and send nothing`() =
        runTest {
            assertThrows<TrackerException.Unauthorized> { bangumi.search("进击的巨人") }

            assertEquals(0, env.server.requestCount)
        }

    @Test
    fun `logout forgets the credentials and the token`() =
        runTest {
            env.logIn()

            bangumi.logout()

            assertFalse(bangumi.isLogged)
            assertEquals("", env.storedToken)
            assertThrows<TrackerException.Unauthorized> { bangumi.search("进击的巨人") }
        }

    @Test
    fun `tokens never show in toString or in exception messages`() =
        runTest {
            env.logIn()
            env.enqueue(body = "{}", code = 401)

            val unauthorized = assertThrows<TrackerException.Unauthorized> { bangumi.search("进击的巨人") }
            val oauth = checkNotNull(bangumi.restoreToken())
            val client = OAuthClient(clientId = "test-client", clientSecret = "test-secret")

            val printed =
                listOf(oauth.toString(), unauthorized.message.orEmpty(), client.toString(), request.toString())

            printed.forEach { text ->
                assertFalse(FAKE_TOKEN in text, text)
                assertFalse(FAKE_REFRESH_TOKEN in text, text)
                assertFalse("test-secret" in text, text)
            }
        }

    @Test
    fun `the user agent helper builds J2K's user agent`() {
        assertEquals(
            "Tachiyomi J2K/1.2.3 (eu.kanade.tachiyomi) (Android) (https://github.com/8-six/tachiyomiJ2K)",
            Bangumi.userAgent(versionName = "1.2.3", applicationId = "eu.kanade.tachiyomi"),
        )
    }
}
