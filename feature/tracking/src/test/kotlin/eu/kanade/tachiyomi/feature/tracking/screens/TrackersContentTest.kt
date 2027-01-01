package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_ACCOUNT_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_LOGO_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TrackerLogoSize
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_LOGIN_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_LOGOUT_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_PASSWORD_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKERS_SCORING_TAG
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

    @Test
    @Config(qualifiers = "w360dp-h800dp-280dpi", fontScale = 1f)
    fun `a tracker logo has the same room on every side and the row is 64 dp tall`() {
        show(trackersState)

        val row = composeRule.onNodeWithTag(TRACKER_ACCOUNT_TAG + TrackerIds.MYANIMELIST).getUnclippedBoundsInRoot()
        val logo =
            composeRule
                .onNodeWithTag(TRACKER_LOGO_TAG + TrackerIds.MYANIMELIST, useUnmergedTree = true)
                .getUnclippedBoundsInRoot()

        assertEquals(TrackerLogoSize.value, logo.width.value, 0.5f)
        assertEquals(TrackerLogoSize.value, logo.height.value, 0.5f)
        assertEquals(64f, row.height.value, 0.5f)
        assertEquals(16f, (logo.left - row.left).value, 0.5f)
        assertEquals(16f, (logo.top - row.top).value, 0.5f)
        assertEquals(16f, (row.bottom - logo.bottom).value, 0.5f)
    }

    @Test
    fun `AniList reads its scoring type again from its dialog`() {
        show(trackersState.copy(dialog = TrackersDialog.Logout(TrackerIds.ANILIST)))
        composeRule.onNodeWithTag(TRACKERS_SCORING_TAG).performClick()

        assertEquals(listOf(TrackersEvent.ScoringUpdateClicked), events)
    }

    private fun show(state: TrackersUiState) {
        composeRule.setContent { TrackersSample(state = state, onEvent = { event -> events += event }) }
    }
}
