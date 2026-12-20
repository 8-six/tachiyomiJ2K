package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_ACCOUNT_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_LOGIN_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_LOGOUT_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_PASSWORD_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_USERNAME_TAG
import eu.kanade.tachiyomi.feature.tracking.state.TrackersDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackersEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackersUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 0.85f)
class TrackersContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<TrackersEvent>()

    @Test
    fun `a row logs in, asks to log out or turns an enhanced tracker on`() {
        show(trackersState)
        composeRule.onNodeWithTag(TRACKER_ACCOUNT_TAG + TrackerIds.KITSU).performClick()
        composeRule.onNodeWithTag(TRACKER_ACCOUNT_TAG + TrackerIds.MYANIMELIST).performClick()
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(TRACKER_ACCOUNT_TAG + TrackerIds.KOMGA))
        composeRule.onNodeWithTag(TRACKER_ACCOUNT_TAG + TrackerIds.KOMGA).performClick()

        assertEquals(
            listOf(
                TrackersEvent.LoginClicked(TrackerIds.KITSU),
                TrackersEvent.LogoutClicked(TrackerIds.MYANIMELIST),
                TrackersEvent.EnhancedToggled(TrackerIds.KOMGA),
            ),
            events,
        )
    }

    @Test
    fun `the rows say who is logged in and the progress switches toggle`() {
        show(trackersState)
        composeRule.onNodeWithText("Logged in as reader").assertExists()
        composeRule.onNodeWithText("Update tracking after reading").performClick()

        assertEquals(listOf(TrackersEvent.UpdateAfterReadingToggled(false)), events)
    }

    @Test
    fun `the login dialog sends the typed user name and password`() {
        show(trackersState.copy(dialog = TrackersDialog.Credentials(TrackerIds.KITSU)))
        composeRule.onNodeWithTag(TRACKERS_USERNAME_TAG).performTextInput("reader@example.com")
        composeRule.onNodeWithTag(TRACKERS_PASSWORD_TAG).performTextInput("hunter2")
        composeRule.onNodeWithTag(TRACKERS_LOGIN_TAG).performClick()

        assertEquals(
            TrackersEvent.CredentialsSubmitted(username = "reader@example.com", password = "hunter2"),
            events.last(),
        )
    }

    @Test
    fun `the login button waits while a login runs`() {
        show(trackersState.copy(dialog = TrackersDialog.Credentials(TrackerIds.MANGA_UPDATES)))

        composeRule.onNodeWithTag(TRACKERS_USERNAME_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(TRACKERS_PASSWORD_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(TRACKERS_LOGIN_TAG).assertIsNotEnabled()
    }

    @Test
    fun `log out asks first`() {
        show(trackersState.copy(dialog = TrackersDialog.Logout(TrackerIds.MYANIMELIST)))
        composeRule.onNodeWithTag(TRACKERS_LOGOUT_TAG).performClick()

        assertEquals(TrackersEvent.LogoutConfirmed, events.last())
    }

    private fun show(state: TrackersUiState) {
        composeRule.setContent { TrackersSample(state = state, onEvent = { event -> events += event }) }
    }
}
