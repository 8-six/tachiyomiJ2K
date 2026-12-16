@file:Suppress("MissingUseCall") // MockWebServer owns the dispatcher and the response buffers.

package eu.kanade.tachiyomi.core.track.anilist

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackPreferenceKeys
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.USER_ID
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.ioFailure
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.json
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.query
import eu.kanade.tachiyomi.core.track.anilist.AnilistTestSupport.status
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.util.concurrent.TimeUnit

class AnilistLoginTest {
    private val server = MockWebServer()
    private val store = FakeTrackStore()
    private val request = OAuthRequest(state = "test-state", codeVerifier = "test-verifier")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `authorization url is J2K's implicit grant with the state`() {
        val anilist = AnilistTestSupport.service(server, store)

        val url = anilist.authorizationUrl(request).toHttpUrl()

        assertEquals(
            "https://anilist.co/api/v2/oauth/authorize",
            url
                .newBuilder()
                .query(null)
                .build()
                .toString(),
        )
        assertEquals("47403", url.queryParameter("client_id"))
        assertEquals("token", url.queryParameter("response_type"))
        assertEquals("test-state", url.queryParameter("state"))
        assertEquals("tachiyomij2k://anilist-auth", anilist.redirectUri)
    }

    @Test
    fun `completing the login stores the token, the user id and the score format`() =
        runTest {
            server.enqueue(json("viewer.json"))
            val anilist = AnilistTestSupport.service(server, store)

            anilist.completeLogin(
                redirect =
                    "tachiyomij2k://anilist-auth#access_token=$FAKE_TOKEN&token_type=Bearer" +
                        "&expires_in=31536000&state=test-state",
                request = request,
            )

            val recorded = server.takeRequest()
            val stored =
                TrackJson.decodeFromString<AnilistOAuth>(store.getString(TrackPreferenceKeys.token(TrackerIds.ANILIST)))

            assertEquals("Bearer $FAKE_TOKEN", recorded.headers["Authorization"])
            assertEquals(AnilistQueries.currentUserQuery(), query(recorded))
            assertTrue(anilist.isLogged)
            assertEquals(USER_ID, anilist.username)
            assertEquals(FAKE_TOKEN, store.getString(TrackPreferenceKeys.password(TrackerIds.ANILIST)))
            assertEquals(Anilist.POINT_100, anilist.scoreType)
            assertEquals(FAKE_TOKEN, stored.accessToken)
            assertEquals(
                AnilistTestSupport.now.toEpochMilli() + TimeUnit.DAYS.toMillis(365),
                stored.expires,
            )
        }

    @Test
    fun `logging in with the token as password works as J2K's settings login`() =
        runTest {
            server.enqueue(json("viewer.json"))
            val anilist = AnilistTestSupport.service(server, store)

            anilist.login(username = "", password = FAKE_TOKEN)

            assertTrue(anilist.isLogged)
            assertEquals(USER_ID, anilist.username)
        }

    @Test
    fun `a redirect with another state is refused without a request`() =
        runTest {
            val anilist = AnilistTestSupport.service(server, store)

            val error =
                ioFailure {
                    anilist.completeLogin(
                        redirect = "tachiyomij2k://anilist-auth#access_token=$FAKE_TOKEN&state=other-state",
                        request = request,
                    )
                }

            assertInstanceOf(TrackerException.OAuthFailed::class.java, error)
            assertEquals(0, server.requestCount)
            assertFalse(anilist.isLogged)
            assertFalse(error.message.orEmpty().contains(FAKE_TOKEN))
        }

    @Test
    fun `a refused or tokenless redirect fails the login`() =
        runTest {
            val anilist = AnilistTestSupport.service(server, store)

            val refused =
                ioFailure {
                    anilist.completeLogin(
                        redirect = "tachiyomij2k://anilist-auth?error=access_denied&state=test-state",
                        request = request,
                    )
                }

            val tokenless =
                ioFailure {
                    anilist.completeLogin(redirect = "tachiyomij2k://anilist-auth#state=test-state", request = request)
                }

            assertInstanceOf(TrackerException.OAuthFailed::class.java, refused)
            assertInstanceOf(TrackerException.OAuthFailed::class.java, tokenless)
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `a rejected token logs out again`() =
        runTest {
            server.enqueue(status(code = 401))
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.login(token = FAKE_TOKEN) }

            assertInstanceOf(TrackerException.Unauthorized::class.java, error)
            assertFalse(anilist.isLogged)
            assertTrue(store.values.isEmpty())
            assertFalse(error.message.orEmpty().contains(FAKE_TOKEN))
        }

    @Test
    fun `an expired token logs out without sending a request`() =
        runTest {
            AnilistTestSupport.logIn(store, expires = AnilistTestSupport.now.toEpochMilli() + 30_000)
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.search("one piece") }

            assertInstanceOf(TrackerException.Unauthorized::class.java, error)
            assertEquals(0, server.requestCount)
            assertFalse(anilist.isLogged)
            assertTrue(store.values.isEmpty())
        }

    @Test
    fun `a stored token that can't be read fails as unauthorized`() =
        runTest {
            AnilistTestSupport.logIn(store)
            store.putString(key = TrackPreferenceKeys.token(TrackerIds.ANILIST), value = "{not json")
            val anilist = AnilistTestSupport.service(server, store)

            val error = ioFailure { anilist.search("one piece") }

            assertInstanceOf(TrackerException.Unauthorized::class.java, error)
            assertEquals(0, server.requestCount)
        }

    @Test
    fun `requests without a login go out unsigned`() =
        runTest {
            server.enqueue(json("search.json"))
            val anilist = AnilistTestSupport.service(server, store)

            anilist.search("one piece")

            assertNull(server.takeRequest().headers["Authorization"])
        }

    @Test
    fun `logging out forgets the token and stops signing requests`() =
        runTest {
            AnilistTestSupport.logIn(store)
            server.enqueue(json("search.json"))
            val anilist = AnilistTestSupport.service(server, store)

            anilist.logout()
            anilist.search("one piece")

            assertNull(server.takeRequest().headers["Authorization"])
            assertTrue(store.values.isEmpty())
            assertFalse(anilist.isLogged)
        }

    @Test
    fun `updating the score type reads it from the viewer`() =
        runTest {
            AnilistTestSupport.logIn(store)
            server.enqueue(json("viewer.json"))
            val anilist = AnilistTestSupport.service(server, store)

            anilist.updateScoreType()

            assertEquals(Anilist.POINT_100, anilist.scoreType)
        }

    @Test
    fun `the token is never printed`() {
        val oauth = AnilistOAuth(accessToken = FAKE_TOKEN, tokenType = "Bearer", expires = 1, expiresIn = 1)
        val messages =
            listOf(
                oauth.toString(),
                TrackerException.Unauthorized(TrackerIds.ANILIST).message,
                TrackerException.OAuthFailed(TrackerIds.ANILIST, "state mismatch").message,
            )

        messages.forEach { assertFalse(it.orEmpty().contains(FAKE_TOKEN)) }
    }
}
