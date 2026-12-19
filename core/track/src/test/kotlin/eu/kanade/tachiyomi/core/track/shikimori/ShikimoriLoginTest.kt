package eu.kanade.tachiyomi.core.track.shikimori

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.bodyText
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.code
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.failureOf
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.json
import eu.kanade.tachiyomi.core.track.shikimori.ShikimoriFixtures.take
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

class ShikimoriLoginTest {
    private val server = MockWebServer()

    private val store = FakeTrackStore()

    private val request = OAuthRequest(state = "test-state", codeVerifier = "test-verifier")

    private val tokenKey = TrackPreferenceKeys.token(TrackerIds.SHIKIMORI)

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the authorization url carries the client, the redirect and the state`() {
        val url = service().authorizationUrl(request).toHttpUrl()

        assertEquals("/oauth/authorize", url.encodedPath)
        assertEquals("test-client", url.queryParameter("client_id"))
        assertEquals(Shikimori.REDIRECT_URI, url.queryParameter("redirect_uri"))
        assertEquals("code", url.queryParameter("response_type"))
        assertEquals("test-state", url.queryParameter("state"))
        assertNull(url.queryParameter("client_secret"))
        assertEquals("tachiyomi://shikimori-auth", service().redirectUri)
    }

    @Test
    fun `completing the login exchanges the code and stores the user and the token`() =
        runTest {
            server.enqueue(json("oauth_token.json"))
            server.enqueue(json("whoami.json"))

            val service = service()

            service.completeLogin(redirect = redirect(code = "test-code"), request = request)

            val exchange = take(server)
            val whoami = take(server)

            assertEquals("POST", exchange.method)
            assertEquals("/oauth/token", exchange.url.encodedPath)
            assertEquals(
                "grant_type=authorization_code&client_id=test-client&client_secret=test-secret&code=test-code" +
                    "&redirect_uri=tachiyomi%3A%2F%2Fshikimori-auth",
                exchange.bodyText(),
            )
            assertNull(exchange.headers["Authorization"])
            assertEquals("/api/users/whoami", whoami.url.encodedPath)
            assertEquals("Bearer ${ShikimoriFixtures.TOKEN}", whoami.headers["Authorization"])

            assertTrue(service.isLogged)
            assertEquals(ShikimoriFixtures.USER_ID, service.username)
            assertEquals(ShikimoriFixtures.TOKEN, store.values[TrackPreferenceKeys.password(TrackerIds.SHIKIMORI)])

            val stored = TrackJson.decodeFromString<ShikimoriOAuth>(checkNotNull(store.values[tokenKey]))

            assertEquals(ShikimoriFixtures.TOKEN, stored.accessToken)
            assertEquals(ShikimoriFixtures.REFRESH_TOKEN, stored.refreshToken)
            // J2K's field names, so a token stored by J2K reads back.
            assertTrue(checkNotNull(store.values[tokenKey]).contains("\"access_token\""))
        }

    @Test
    fun `login with the code as the password works as in J2K`() =
        runTest {
            server.enqueue(json("oauth_token.json"))
            server.enqueue(json("whoami.json"))

            val service = service()

            service.login(username = "", password = "test-code")

            assertTrue(take(server).bodyText().contains("code=test-code"))
            assertTrue(service.isLogged)
        }

    @Test
    fun `a failed login logs out`() =
        runTest {
            server.enqueue(json("oauth_token.json"))
            server.enqueue(code(401))

            val service = service()
            val error =
                failureOf<TrackerException.Unauthorized> {
                    service.completeLogin(redirect = redirect(code = "test-code"), request = request)
                }

            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
            assertFalse(error.message.orEmpty().contains(ShikimoriFixtures.TOKEN))
        }

    @Test
    fun `a refused token exchange is unauthorized and leaves nothing stored`() =
        runTest {
            server.enqueue(code(401))

            failureOf<TrackerException.Unauthorized> { service().login(username = "", password = "test-code") }

            assertTrue(store.values.isEmpty())
        }

    @Test
    fun `a redirect with another state is refused before any request`() =
        runTest {
            val error =
                failureOf<TrackerException.OAuthFailed> {
                    service().completeLogin(
                        redirect = "tachiyomi://shikimori-auth?code=test-code&state=other-state",
                        request = request,
                    )
                }

            assertEquals(0, server.requestCount)
            assertFalse(error.message.orEmpty().contains("test-code"))
            assertFalse(error.message.orEmpty().contains("test-state"))
        }

    @Test
    fun `a redirect without a code, with an error or elsewhere is refused`() =
        runTest {
            val service = service()

            failureOf<TrackerException.OAuthFailed> {
                service.completeLogin(redirect = "tachiyomi://shikimori-auth?state=test-state", request = request)
            }

            failureOf<TrackerException.OAuthFailed> {
                service.completeLogin(
                    redirect = "tachiyomi://shikimori-auth?error=access_denied&state=test-state",
                    request = request,
                )
            }

            failureOf<TrackerException.OAuthFailed> {
                service
                    .completeLogin(
                        redirect = "tachiyomi://other-auth?code=test-code&state=test-state",
                        request = request,
                    )
            }

            assertEquals(0, server.requestCount)
        }

    @Test
    fun `without client credentials login is not configured`() =
        runTest {
            val service =
                ShikimoriFixtures.service(
                    server = server,
                    store = store,
                    oauthClient = OAuthClient(clientId = "", clientSecret = ""),
                )

            assertThrows<TrackerException.NotConfigured> { service.authorizationUrl(request) }
            failureOf<TrackerException.NotConfigured> {
                service.completeLogin(redirect = redirect(code = "test-code"), request = request)
            }

            failureOf<TrackerException.NotConfigured> { service.login(username = "", password = "test-code") }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `an expired token is refreshed before the request`() =
        runTest {
            ShikimoriFixtures.logIn(store)
            server.enqueue(json("oauth_token_refreshed.json"))
            server.enqueue(json("search_mangas.json"))

            service(nowMillis = ShikimoriFixtures.LATER_MILLIS).search("berserk")

            val refresh = take(server)
            val search = take(server)

            assertEquals("/oauth/token", refresh.url.encodedPath)
            assertEquals(
                "grant_type=refresh_token&client_id=test-client&client_secret=test-secret" +
                    "&refresh_token=${ShikimoriFixtures.REFRESH_TOKEN}",
                refresh.bodyText(),
            )
            assertEquals("Bearer ${ShikimoriFixtures.REFRESHED_TOKEN}", search.headers["Authorization"])
            assertTrue(checkNotNull(store.values[tokenKey]).contains(ShikimoriFixtures.REFRESHED_TOKEN))
        }

    @Test
    fun `a failed refresh goes on with the old token, as in J2K`() =
        runTest {
            ShikimoriFixtures.logIn(store)
            server.enqueue(code(400))
            server.enqueue(code(401))

            failureOf<TrackerException.Unauthorized> {
                service(nowMillis = ShikimoriFixtures.LATER_MILLIS).search("berserk")
            }

            take(server)

            assertEquals("Bearer ${ShikimoriFixtures.TOKEN}", take(server).headers["Authorization"])
        }

    @Test
    fun `a refresh that answers malformed json is an invalid response`() =
        runTest {
            ShikimoriFixtures.logIn(store)
            server.enqueue(MockResponse.Builder().body("{\"access_token\":").build())

            failureOf<TrackerException.InvalidResponse> {
                service(nowMillis = ShikimoriFixtures.LATER_MILLIS).search("berserk")
            }

            assertEquals(1, server.requestCount)
        }

    @Test
    fun `without a token requests are unauthorized and never sent`() =
        runTest {
            failureOf<TrackerException.Unauthorized> { service().search("berserk") }

            assertEquals(0, server.requestCount)
        }

    @Test
    fun `logout forgets the token`() =
        runTest {
            ShikimoriFixtures.logIn(store)

            val service = service()

            service.logout()

            assertFalse(service.isLogged)
            assertTrue(store.values.isEmpty())
            failureOf<TrackerException.Unauthorized> { service.search("berserk") }
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `the token never shows in toString or exception messages`() {
        val oauth =
            ShikimoriOAuth(
                accessToken = ShikimoriFixtures.TOKEN,
                tokenType = "Bearer",
                createdAt = 1_765_843_200L,
                expiresIn = 86_400L,
                refreshToken = ShikimoriFixtures.REFRESH_TOKEN,
            )
        val printed =
            listOf(
                "$oauth",
                ShikimoriFixtures.oauthClient.toString(),
                request.toString(),
                TrackerException.Unauthorized(TrackerIds.SHIKIMORI).message.orEmpty(),
                TrackerException.InvalidResponse(TrackerIds.SHIKIMORI).message.orEmpty(),
            )

        printed.forEach { text ->
            assertFalse(text.contains(ShikimoriFixtures.TOKEN), text)
            assertFalse(text.contains(ShikimoriFixtures.REFRESH_TOKEN), text)
            assertFalse(text.contains("test-secret"), text)
        }
    }

    private fun service(nowMillis: Long = ShikimoriFixtures.NOW_MILLIS): Shikimori =
        ShikimoriFixtures.service(server = server, store = store, nowMillis = nowMillis)

    private fun redirect(code: String): String = "tachiyomi://shikimori-auth?code=$code&state=test-state"
}
