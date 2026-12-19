package eu.kanade.tachiyomi.feature.tracking.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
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
import org.junit.jupiter.api.extension.RegisterExtension
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class TrackersViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val store = MemoryTrackStore()
    private val tracker = FakeTracker(id = 3, store = store, name = "Kitsu")
    private val browser = FakeOAuthTracker(id = 2, store = store)
    private val unconfigured =
        FakeOAuthTracker(id = 4, store = store, redirectUri = "tachiyomi://x", isConfigured = false)
    private val server = FakeEnhancedTracker(id = 6, store = store)
    private val sources = FakeTrackerSources()
    private val catalog = TrackerCatalog(listOf(browser, tracker, unconfigured, server), sources)
    private val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    @Test
    fun `lists services by login kind and enhanced trackers only with their source`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(this)

            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(listOf(2, 3, 4), state.services.map { it.syncId })
            assertEquals(TrackerLoginKind.BROWSER, state.services[0].loginKind)
            assertEquals(TrackerLoginKind.CREDENTIALS, state.services[1].loginKind)
            assertTrue(state.services[1].isEmailLogin)
            assertTrue(state.enhanced.isEmpty())

            sources.classNames = mapOf(9L to FakeEnhancedTracker.SOURCE_CLASS)
            viewModel.onEvent(TrackersEvent.Resumed)

            assertEquals(
                listOf(6),
                viewModel.state.value.enhanced
                    .map { it.syncId },
            )
            assertEquals(
                TrackerLoginKind.ENHANCED,
                viewModel.state.value.enhanced[0]
                    .loginKind,
            )
        }

    @Test
    fun `password login keeps the dialog open on failure and closes it once logged in`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(this)

            advanceUntilIdle()

            viewModel.onEvent(TrackersEvent.LoginClicked(3))
            assertEquals(TrackersDialog.Credentials(3), viewModel.state.value.dialog)

            viewModel.onEvent(TrackersEvent.CredentialsSubmitted(username = "reader", password = "wrong"))
            advanceUntilIdle()

            assertEquals(TrackersMessage.Failed("Kitsu", TrackingError.UNAUTHORIZED), viewModel.state.value.message)
            assertEquals(TrackersDialog.Credentials(3), viewModel.state.value.dialog)
            assertFalse(
                viewModel.state.value.services[1]
                    .isBusy,
            )

            viewModel
                .onEvent(TrackersEvent.CredentialsSubmitted(username = " reader ", password = FakeTracker.PASSWORD))
            advanceUntilIdle()

            assertEquals(TrackersMessage.LoggedIn("Kitsu"), viewModel.state.value.message)
            assertNull(viewModel.state.value.dialog)
            assertTrue(
                viewModel.state.value.services[1]
                    .isLogged,
            )
            assertEquals(
                "reader",
                viewModel.state.value.services[1]
                    .username,
            )
        }

    @Test
    fun `a network failure while logging in says so`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(this)

            tracker.failure = IOException("offline")

            viewModel.onEvent(TrackersEvent.LoginClicked(3))
            viewModel.onEvent(TrackersEvent.CredentialsSubmitted(username = "reader", password = FakeTracker.PASSWORD))
            advanceUntilIdle()

            assertEquals(TrackersMessage.Failed("Kitsu", TrackingError.NETWORK), viewModel.state.value.message)
        }

    @Test
    fun `browser login opens the address once and the redirect logs in`() =
        runTest(main.testDispatcher) {
            val sessions = sessions(this)
            val viewModel =
                TrackersViewModel(
                    preferences = preferences,
                    catalog = catalog,
                    sessions = sessions,
                    ioDispatcher = StandardTestDispatcher(testScheduler),
                )

            advanceUntilIdle()

            viewModel.onEvent(TrackersEvent.LoginClicked(2))
            val url = checkNotNull(viewModel.state.value.authUrl)

            viewModel.onEvent(TrackersEvent.AuthUrlOpened)
            assertNull(viewModel.state.value.authUrl)

            sessions.complete("tachiyomij2k://fake-auth?code=1&state=${url.substringAfter("state=")}")
            advanceUntilIdle()

            assertEquals(TrackersMessage.LoggedIn(browser.name), viewModel.state.value.message)
            assertTrue(
                viewModel.state.value.services[0]
                    .isLogged,
            )
            assertNull(sessions.statuses.value[2])
        }

    @Test
    fun `a build without the client says so instead of opening the browser`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(this)

            viewModel.onEvent(TrackersEvent.LoginClicked(4))

            assertNull(viewModel.state.value.authUrl)
            assertEquals(
                TrackersMessage.Failed(unconfigured.name, TrackingError.NOT_CONFIGURED),
                viewModel.state.value.message,
            )
        }

    @Test
    fun `logout asks first and enhanced trackers toggle`() =
        runTest(main.testDispatcher) {
            tracker.logIn()
            sources.classNames = mapOf(9L to FakeEnhancedTracker.SOURCE_CLASS)
            val viewModel = viewModel(this)

            advanceUntilIdle()

            viewModel.onEvent(TrackersEvent.LogoutClicked(3))
            assertEquals(TrackersDialog.Logout(3), viewModel.state.value.dialog)
            viewModel.onEvent(TrackersEvent.LogoutConfirmed)

            assertFalse(tracker.isLogged)
            assertNull(viewModel.state.value.dialog)

            viewModel.onEvent(TrackersEvent.EnhancedToggled(6))
            assertTrue(
                viewModel.state.value.enhanced
                    .single()
                    .isLogged,
            )
            viewModel.onEvent(TrackersEvent.EnhancedToggled(6))
            assertFalse(
                viewModel.state.value.enhanced
                    .single()
                    .isLogged,
            )
        }

    @Test
    fun `progress switches persist`() =
        runTest(main.testDispatcher) {
            val viewModel = viewModel(this)

            viewModel.onEvent(TrackersEvent.UpdateAfterReadingToggled(false))
            viewModel.onEvent(TrackersEvent.UpdateWhenMarkedReadToggled(true))
            viewModel.onEvent(TrackersEvent.AutoSyncToggled(true))

            assertFalse(preferences.autoUpdateTrack().get())
            assertTrue(preferences.trackMarkedAsRead().get())
            assertTrue(preferences.autoSyncProgressFromTrackers().get())
            assertEquals(
                TrackingProgressSettings(
                    isUpdatedAfterReading = false,
                    isUpdatedWhenMarkedRead = true,
                    isAutoSyncedFromTrackers = true,
                ),
                viewModel.state.value.progress,
            )
        }

    private fun sessions(scope: TestScope): TrackerLoginSessions =
        TrackerLoginSessions(
            catalog = catalog,
            scope = scope,
            ioDispatcher = StandardTestDispatcher(scope.testScheduler),
        )

    private fun viewModel(scope: TestScope): TrackersViewModel =
        TrackersViewModel(
            preferences = preferences,
            catalog = catalog,
            sessions = sessions(scope),
            ioDispatcher = StandardTestDispatcher(scope.testScheduler),
        )
}
