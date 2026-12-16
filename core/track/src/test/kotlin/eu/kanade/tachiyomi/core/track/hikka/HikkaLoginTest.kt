package eu.kanade.tachiyomi.core.track.hikka

import eu.kanade.tachiyomi.core.track.FakeTrackStore
import eu.kanade.tachiyomi.core.track.TrackCredentials
import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.TrackTestClients
import eu.kanade.tachiyomi.core.track.TrackerException
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.FAKE_CLIENT
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.FAKE_SECRET
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.FAKE_TOKEN
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.FAR_EXPIRATION
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.USERNAME
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.bodyJson
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.fixture
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.json
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.loggedInStore
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.oauthClient
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.service
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.status
import eu.kanade.tachiyomi.core.track.hikka.HikkaTestSupport.storedOAuth
import eu.kanade.tachiyomi.core.track.hikka.dto.HKOAuth
import eu.kanade.tachiyomi.core.track.oauth.OAuthClient
import eu.kanade.tachiyomi.core.track.oauth.OAuthRequest
import kotlinx.coroutines.test.runTest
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

class HikkaLoginTest {
    private val server = MockWebServer()

    private val request = OAuthRequest(state = "fake-state", codeVerifier = "fake-verifier")

    private val redirect = "tachiyomij2k://hikka-auth?reference=fake-reference&state=fake-state"

    private val unconfigured = OAuthClient(clientId = FAKE_CLIENT, clientSecret = "")

    @BeforeEach
    fun setUp() {
        server.start()
    }

    @AfterEach
    fun tearDown() {
        server.close()
    }

    @Test
    fun `the authorization address carries the client reference, the scope and the state`() {
        val url =
            Hikka(
                credentials = TrackCredentials(FakeTrackStore()),
                client = TrackTestClients.client(),
                oauthClient = oauthClient,
            ).authorizationUrl(request)
                .toHttpUrl()

        assertEquals("https", url.scheme)
        assertEquals("hikka.io", url.host)
        assertEquals("/oauth", url.encodedPath)
        assertEquals(FAKE_CLIENT, url.queryParameter("reference"))
        assertEquals("readlist,read:user-details", url.queryParameter("scope"))
        assertEquals("fake-state", url.queryParameter("state"))
        assertFalse(url.toString().contains(FAKE_SECRET))
    }

    @Test
    fun `login exchanges the reference with the client secret, stores the token and saves the user name`() =
        runTest {
            val store = FakeTrackStore()
            val service = service(server = server, store = store)

            server.enqueue(json("auth_token.json"))
            server.enqueue(json("user_me.json"))

            service.completeLogin(redirect = redirect, request = request)

            val exchange = server.takeRequest()

            assertEquals("POST", exchange.method)
            assertEquals("/auth/token", exchange.url.encodedPath)
            assertEquals(
                """{"request_reference":"fake-reference","client_secret":"$FAKE_SECRET"}""",
                exchange.bodyJson(),
            )
            assertNull(exchange.headers["auth"])
            val user = server.takeRequest()

            assertEquals("GET", user.method)
            assertEquals("/user/me", user.url.encodedPath)
            assertEquals(FAKE_TOKEN, user.headers["auth"])
            assertEquals("application/json", user.headers["accept"])
            assertTrue(service.isLogged)
            assertEquals(USERNAME, service.username)
            assertEquals(FAKE_TOKEN, TrackCredentials(store).password(TrackerIds.HIKKA))
            val stored = storedOAuth(store)

            assertEquals(FAKE_TOKEN, stored.accessToken)
            assertEquals(FAR_EXPIRATION, stored.expiration)
        }

    @Test
    fun `the token is stored with J2K's field names`() =
        runTest {
            val store = FakeTrackStore()

            server.enqueue(json("auth_token.json"))
            server.enqueue(json("user_me.json"))
            service(server = server, store = store).completeLogin(redirect = redirect, request = request)

            assertEquals(
                """{"secret":"$FAKE_TOKEN","expiration":$FAR_EXPIRATION,"created":1734300000}""",
                TrackCredentials(store).token(TrackerIds.HIKKA),
            )
        }

    @Test
    fun `a redirect with another state is refused before any request`() {
        val forged = "tachiyomij2k://hikka-auth?reference=fake-reference&state=other-state"

        val error =
            assertThrows<TrackerException.OAuthFailed> {
                runTest { service(server = server, store = FakeTrackStore()).completeLogin(forged, request) }
            }

        assertTrue(error.message.orEmpty().contains("state mismatch"))
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a redirect without state logs in, since Hikka's flow may not send it back`() =
        runTest {
            val service = service(server = server, store = FakeTrackStore())

            server.enqueue(json("auth_token.json"))
            server.enqueue(json("user_me.json"))
            service.completeLogin(redirect = "tachiyomij2k://hikka-auth?reference=fake-reference", request = request)

            assertTrue(service.isLogged)
            assertEquals(USERNAME, service.username)
        }

    @Test
    fun `a forged redirect leaves the current login alone`() {
        val store = loggedInStore()
        val forged = "tachiyomij2k://hikka-auth?reference=fake-reference&state=other-state"

        assertThrows<TrackerException.OAuthFailed> {
            runTest { service(server = server, store = store).completeLogin(forged, request) }
        }

        assertTrue(store.values.isNotEmpty())
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a redirect without a reference logs out, as J2K's login activity does`() {
        val store = loggedInStore()
        val referenceless = "tachiyomij2k://hikka-auth?state=fake-state"

        assertThrows<TrackerException.OAuthFailed> {
            runTest { service(server = server, store = store).completeLogin(referenceless, request) }
        }

        assertTrue(store.values.isEmpty())
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a failed login logs out`() {
        val store = FakeTrackStore()
        val service = service(server = server, store = store)

        server.enqueue(json("auth_token.json"))
        server.enqueue(status(401))

        assertThrows<TrackerException.Unauthorized> { runTest { service.completeLogin(redirect, request) } }

        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a refused exchange logs out`() {
        val store = FakeTrackStore()

        server.enqueue(status(400))

        val error =
            assertThrows<TrackerException.Http> {
                runTest { service(server = server, store = store).completeLogin(redirect, request) }
            }

        assertEquals(400, error.code)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `without a client secret the login is NotConfigured`() {
        val service = service(server = server, store = FakeTrackStore(), client = unconfigured)

        assertThrows<TrackerException.NotConfigured> { service.authorizationUrl(request) }
        assertThrows<TrackerException.NotConfigured> { runTest { service.completeLogin(redirect, request) } }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `the username and password login is refused`() {
        assertThrows<TrackerException.OAuthFailed> {
            runTest {
                service(server = server, store = FakeTrackStore()).login(username = USERNAME, password = "fake-ref")
            }
        }

        assertEquals(0, server.requestCount)
    }

    @Test
    fun `a token near its expiry is renewed through user me and token info, then stored`() =
        runTest {
            val store = loggedInStore(expiration = 0L)

            server.enqueue(json("user_me.json"))
            server.enqueue(json("token_info.json"))
            server.enqueue(json("search.json"))

            service(server = server, store = store).search("Berserk")

            val touch = server.takeRequest()

            assertEquals("/user/me", touch.url.encodedPath)
            assertEquals(FAKE_TOKEN, touch.headers["auth"])
            val info = server.takeRequest()

            assertEquals("/auth/token/info", info.url.encodedPath)
            assertEquals(FAKE_TOKEN, info.headers["auth"])
            val search = server.takeRequest()

            assertEquals("/manga", search.url.encodedPath)
            assertEquals(FAKE_TOKEN, search.headers["auth"])
            val stored = storedOAuth(store)

            assertEquals(FAR_EXPIRATION, stored.expiration)
            assertEquals(1_734_300_000L, stored.created)
            assertFalse(stored.isExpired())
        }

    @Test
    fun `a refused renewal logs out and is Unauthorized`() {
        val store = loggedInStore(expiration = 0L)
        val service = service(server = server, store = store)

        server.enqueue(status(401))

        assertThrows<TrackerException.Unauthorized> { runTest { service.search("Berserk") } }

        assertEquals(1, server.requestCount)
        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
    }

    @Test
    fun `a failed token info keeps the login and fails the call`() {
        val store = loggedInStore(expiration = 0L)

        server.enqueue(json("user_me.json"))
        server.enqueue(status(500))

        val error =
            assertThrows<TrackerException.Http> { runTest { service(server = server, store = store).search("x") } }

        assertEquals(500, error.code)
        assertEquals(2, server.requestCount)
        assertEquals(FAKE_TOKEN, storedOAuth(store).accessToken)
    }

    @Test
    fun `a token expires five minutes early`() {
        val now = 1_000_000L * 1000L

        assertFalse(HKOAuth(accessToken = FAKE_TOKEN, expiration = 1_000_301L, created = 0L).isExpired(now))
        assertTrue(HKOAuth(accessToken = FAKE_TOKEN, expiration = 1_000_300L, created = 0L).isExpired(now))
    }

    @Test
    fun `logged out calls are Unauthorized without a request`() {
        assertThrows<TrackerException.Unauthorized> {
            runTest { service(server = server, store = FakeTrackStore()).search("Berserk") }
        }

        assertEquals(0, server.requestCount)
    }

    @Test
    fun `logout forgets the token`() {
        val store = loggedInStore()
        val service = service(server = server, store = store)

        service.logout()

        assertFalse(service.isLogged)
        assertTrue(store.values.isEmpty())
        assertThrows<TrackerException.Unauthorized> { runTest { service.search("Berserk") } }
        assertEquals(0, server.requestCount)
    }

    @Test
    fun `tokens and the client secret never show in toString or error messages`() {
        val oauth = TrackJson.decodeFromString(HKOAuth.serializer(), fixture("auth_token.json"))

        server.enqueue(status(401))
        val refused = assertThrows<TrackerException> { runTest { service(server = server).search("Berserk") } }
        val errors =
            listOf(
                TrackerException.Unauthorized(TrackerIds.HIKKA),
                TrackerException.Http(syncId = TrackerIds.HIKKA, code = 500),
                TrackerException.InvalidResponse(TrackerIds.HIKKA),
                TrackerException.NotConfigured(TrackerIds.HIKKA),
                TrackerException.OAuthFailed(syncId = TrackerIds.HIKKA, reason = "state mismatch"),
            )
        val texts = (listOf<Any>(oauth, oauthClient, request, refused) + errors).map { it.toString() }

        texts.forEach { text ->
            assertFalse(text.contains(FAKE_TOKEN), text)
            assertFalse(text.contains(FAKE_SECRET), text)
        }
    }
}
