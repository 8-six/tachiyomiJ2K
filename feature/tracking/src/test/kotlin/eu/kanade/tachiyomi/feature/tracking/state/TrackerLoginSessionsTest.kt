package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.track.TrackerException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows

@OptIn(ExperimentalCoroutinesApi::class)
class TrackerLoginSessionsTest {
    private val store = MemoryTrackStore()
    private val browser = FakeOAuthTracker(id = 2, store = store)
    private val unconfigured =
        FakeOAuthTracker(id = 4, store = store, redirectUri = "tachiyomi://other-auth", isConfigured = false)
    private val comick = FakeOAuthTracker(id = 12, store = store, redirectUri = "app.houri:/comick-auth")
    private val catalog =
        TrackerCatalog(
            services = listOf(FakeTracker(id = 1, store = store), browser, unconfigured, comick),
            sources = FakeTrackerSources(),
        )

    @Test
    fun `the redirect with the request's state logs in`() =
        runTest {
            val sessions = sessions(this)
            val url = checkNotNull(sessions.start(2))
            val state = url.substringAfter("state=")

            assertEquals(TrackerLoginStatus.Waiting, sessions.statuses.value[2])
            assertTrue(sessions.complete("tachiyomij2k://fake-auth?code=1&state=$state"))
            assertEquals(TrackerLoginStatus.Finishing, sessions.statuses.value[2])

            advanceUntilIdle()

            assertEquals(TrackerLoginStatus.Done, sessions.statuses.value[2])
            assertTrue(browser.isLogged)

            sessions.acknowledge(2)
            assertNull(sessions.statuses.value[2])
        }

    @Test
    fun `a wrong state fails and a redirect without a request has expired`() =
        runTest {
            val sessions = sessions(this)

            assertTrue(sessions.complete("tachiyomij2k://fake-auth?code=1&state=x"))
            assertEquals(TrackerLoginStatus.Failed(TrackingError.LOGIN_EXPIRED), sessions.statuses.value[2])

            sessions.start(2)
            sessions.complete("tachiyomij2k://fake-auth?code=1&state=forged")
            advanceUntilIdle()

            assertEquals(TrackerLoginStatus.Failed(TrackingError.LOGIN_FAILED), sessions.statuses.value[2])
            assertFalse(browser.isLogged)
        }

    @Test
    fun `other addresses are not taken and ComicK's path redirect is`() =
        runTest {
            val sessions = sessions(this)

            assertFalse(sessions.complete("https://example.com/anilist-auth"))
            assertFalse(sessions.complete("not a uri at all"))
            assertNull(sessions.start(1))
            assertThrows<TrackerException.NotConfigured> { sessions.start(4) }

            val state = checkNotNull(sessions.start(12)).substringAfter("state=")

            assertTrue(sessions.complete("app.houri:/comick-auth?code=1&state=$state"))
            advanceUntilIdle()
            assertTrue(comick.isLogged)
        }

    private fun sessions(scope: TestScope): TrackerLoginSessions =
        TrackerLoginSessions(
            catalog = catalog,
            scope = scope,
            ioDispatcher = StandardTestDispatcher(scope.testScheduler),
        )
}
