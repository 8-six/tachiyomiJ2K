package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextReplacement
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.ui.components.TACHI_CHOICE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKERS_ADD_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_ADD_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_CARD_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_CHAPTERS_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_DATE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_LESS_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_LOGIN_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_MENU_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_MORE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_SCORE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_STATUS_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACK_SEARCH_FIELD_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACK_SEARCH_RESULT_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TrackingSheetActions
import eu.kanade.tachiyomi.feature.tracking.components.formatDate
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKING_CHAPTERS_FIELD_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKING_DIALOG_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKING_REMOVE_ALSO_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKING_REPLACE_KEEP_TAG
import eu.kanade.tachiyomi.feature.tracking.state.TrackDate
import eu.kanade.tachiyomi.feature.tracking.state.TrackingDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackingError
import eu.kanade.tachiyomi.feature.tracking.state.TrackingMessage
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackingSheetUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TrackingSheetContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<TrackingSheetEvent>()

    @Test
    fun `the cells of a linked tracker change or open their value and an unlinked one adds`() {
        show(sheetState)
        composeRule.onNodeWithTag(TRACKER_STATUS_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithTag(TRACKER_LESS_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithTag(TRACKER_MORE_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithTag(TRACKER_CHAPTERS_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithTag(TRACKER_SCORE_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithTag(TRACKER_DATE_TAG + TrackDate.FINISHED.name + "_" + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithTag(TRACKERS_ADD_TAG).performClick()
        composeRule.onNodeWithTag(TRACKER_ADD_TAG + TrackerIds.MYANIMELIST).performClick()

        assertEquals(
            listOf(
                TrackingSheetEvent.StatusClicked(TrackerIds.ANILIST),
                TrackingSheetEvent.ChaptersStepped(TrackerIds.ANILIST, delta = -1),
                TrackingSheetEvent.ChaptersStepped(TrackerIds.ANILIST, delta = 1),
                TrackingSheetEvent.ChaptersClicked(TrackerIds.ANILIST),
                TrackingSheetEvent.ScoreClicked(TrackerIds.ANILIST),
                TrackingSheetEvent.DateEditClicked(TrackerIds.ANILIST, TrackDate.FINISHED),
                TrackingSheetEvent.AddClicked(TrackerIds.MYANIMELIST),
            ),
            events,
        )
    }

    @Test
    fun `the card shows the linked work and each value says what it is`() {
        show(sheetState)
        composeRule.onNodeWithText("Private · Blue Period").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Status: Reading").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Chapters: 12 / 60").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Score: 8").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Finished: Suggested: Nov 26, 2023").assertIsDisplayed()
        composeRule.onNodeWithText("Private · Blue Period").performClick()

        assertEquals(TrackingSheetEvent.TitleClicked(TrackerIds.ANILIST), events.last())
    }

    @Test
    fun `the other trackers are behind the add button and each one adds or logs in`() {
        show(sheetState)
        composeRule.onNodeWithText("Not logged in").assertDoesNotExist()
        composeRule.onNodeWithTag(TRACKERS_ADD_TAG).performClick()
        composeRule.onNodeWithText("Not logged in").assertIsDisplayed()
        composeRule.onNodeWithTag(TRACKER_LOGIN_TAG + TrackerIds.KITSU).performClick()
        composeRule.onNodeWithTag(TRACKERS_ADD_TAG).performClick()
        composeRule.onNodeWithTag(TRACKER_ADD_TAG + TrackerIds.MYANIMELIST).performClick()

        assertEquals(
            listOf(
                TrackingSheetEvent.LoginClicked(TrackerIds.KITSU),
                TrackingSheetEvent.AddClicked(TrackerIds.MYANIMELIST),
            ),
            events,
        )
    }

    @Test
    fun `with nobody logged in every tracker offers its login`() {
        show(loggedOutState)
        composeRule.onNodeWithText("Track on").assertIsDisplayed()
        composeRule.onNodeWithTag(TRACKER_LOGIN_TAG + TrackerIds.MYANIMELIST).performClick()

        assertEquals(TrackingSheetEvent.LoginClicked(TrackerIds.MYANIMELIST), events.last())
    }

    @Test
    fun `a tracker without scores or dates ends its card at the chapters`() {
        show(linkedState.copy(items = linkedState.items.filter { it.syncId == TrackerIds.KOMGA }))

        composeRule.onNodeWithContentDescription("Status: Unread").assertIsDisplayed()
        composeRule.onNodeWithText("Started").assertDoesNotExist()
        composeRule.onNodeWithText("Score").assertDoesNotExist()
    }

    @Test
    fun `the overflow menu removes the tracking or makes it public`() {
        show(sheetState)
        composeRule.onNodeWithTag(TRACKER_MENU_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithText("Track publicly").performClick()
        composeRule.onNodeWithTag(TRACKER_MENU_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithText("Remove").performClick()

        assertEquals(
            listOf(
                TrackingSheetEvent.PrivateToggled(TrackerIds.ANILIST),
                TrackingSheetEvent.RemoveClicked(TrackerIds.ANILIST),
            ),
            events,
        )
    }

    @Test
    fun `the header refreshes only with a linked tracker`() {
        var state by mutableStateOf(sheetState)

        composeRule.setContent {
            SheetSample(state = state, actions = TrackingSheetActions(onEvent = { event -> events += event }))
        }

        composeRule.onNodeWithTag(TRACKING_REFRESH_TAG).performClick()
        assertEquals(listOf<TrackingSheetEvent>(TrackingSheetEvent.RefreshClicked), events)

        state = sheetState.copy(items = listOf(unlinkedItem))
        composeRule.onNodeWithTag(TRACKING_REFRESH_TAG).assertDoesNotExist()
    }

    @Test
    fun `closing the search goes back to the trackers`() {
        var state by mutableStateOf(searchState)

        composeRule.setContent { SheetSample(state = state) }
        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).assertIsDisplayed()

        state = sheetState
        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(TRACKER_CARD_TAG + TrackerIds.ANILIST).assertIsDisplayed()
    }

    @Test
    fun `coming back from the browser reports the tracker once`() {
        val owner = TestLifecycleOwner(Lifecycle.State.RESUMED)
        val opened = mutableListOf<String>()
        val uris =
            object : UriHandler {
                override fun openUri(uri: String) {
                    opened += uri
                }
            }

        composeRule.setContent {
            CompositionLocalProvider(LocalLifecycleOwner provides owner, LocalUriHandler provides uris) {
                SheetSample(state = sheetState, actions = TrackingSheetActions(onEvent = { events += it }))
            }
        }

        composeRule.onNodeWithTag(TRACKER_MENU_TAG + TrackerIds.ANILIST).performClick()
        composeRule.onNodeWithText("Open in browser").performClick()
        composeRule.waitForIdle()
        assertEquals(listOf(linkedEntry.url), opened)
        assertEquals(emptyList<TrackingSheetEvent>(), events)

        repeat(2) {
            composeRule.runOnIdle { owner.currentState = Lifecycle.State.STARTED }
            composeRule.runOnIdle { owner.currentState = Lifecycle.State.RESUMED }
        }

        composeRule.waitForIdle()

        assertEquals(listOf<TrackingSheetEvent>(TrackingSheetEvent.BrowserReturned(TrackerIds.ANILIST)), events)
    }

    @Test
    fun `the search panel searches again, picks a result and goes back`() {
        show(searchState)
        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).performImeAction()
        composeRule.onNodeWithTag(TRACK_SEARCH_RESULT_TAG + 0).performClick()
        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).performTextReplacement("Blue")
        composeRule.onNodeWithContentDescription("Close search").performClick()

        assertEquals(
            listOf(
                TrackingSheetEvent.SearchSubmitted,
                TrackingSheetEvent.ResultSelected(0),
                TrackingSheetEvent.QueryChanged("Blue"),
                TrackingSheetEvent.SearchClosed,
            ),
            events,
        )
    }

    @Test
    fun `a picked result is tracked in private or for all to see`() {
        show(pickedState)
        composeRule.onNodeWithTag(TRACK_SEARCH_RESULT_TAG + 0).assertIsSelected()
        composeRule.onNodeWithText("Blue Period, on MyAnimeList").assertIsDisplayed()
        composeRule.onNodeWithText("Track privately").performClick()
        composeRule.onNodeWithText("Track").performClick()

        assertEquals(
            listOf(
                TrackingSheetEvent.ResultPicked(index = 0, isPrivate = true),
                TrackingSheetEvent.ResultPicked(index = 0, isPrivate = false),
            ),
            events,
        )
    }

    @Test
    fun `a tracker without private entries only offers to track`() {
        show(pickedState.copy(search = pickedState.search?.copy(isPrivateSupported = false)))
        composeRule.onNodeWithText("Track privately").assertDoesNotExist()
        composeRule.onNodeWithText("Track").performClick()

        assertEquals(TrackingSheetEvent.ResultPicked(index = 0, isPrivate = false), events.last())
    }

    @Test
    fun `nothing is tracked before a result is picked, and the query can be cleared`() {
        show(searchState)
        composeRule.onNodeWithText("Track").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Clear search").performClick()

        assertEquals(TrackingSheetEvent.QueryChanged(""), events.last())
    }

    @Test
    fun `a date of this year leaves the year out`() {
        assertEquals("Nov 14", formatDate(millis = STARTED_AT, now = SUGGESTED_FINISH))
        assertEquals("Nov 14, 2023", formatDate(millis = STARTED_AT, now = SUGGESTED_FINISH * 2))
    }

    @Test
    fun `the empty sheet keeps its title and says no tracker can follow`() {
        show(TrackingSheetUiState(isLoading = false))

        composeRule.onNodeWithText("Tracking").assertIsDisplayed()
        composeRule.onNodeWithText("No tracker can follow this entry").assertIsDisplayed()
    }

    @Test
    fun `an empty search says so`() {
        show(searchState.copy(search = searchState.search?.copy(results = emptyList())))

        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close search").assertIsDisplayed()
        composeRule.onNodeWithText("No results found").assertIsDisplayed()
    }

    @Test
    fun `a failed search shows the error with retry and keeps search and back`() {
        show(
            searchState.copy(
                search =
                    searchState.search?.copy(
                        isLoading = false,
                        results = emptyList(),
                        error = TrackingError.NETWORK,
                    ),
            ),
        )

        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Track on MyAnimeList").assertIsDisplayed()
        composeRule.onNodeWithText("Search failed").assertIsDisplayed()
        composeRule.onNodeWithText("Could not reach MyAnimeList").assertIsDisplayed()
        composeRule.onNodeWithText("Retry").performClick()
        composeRule.onNodeWithContentDescription("Close search").performClick()

        assertEquals(
            listOf(TrackingSheetEvent.SearchSubmitted, TrackingSheetEvent.SearchClosed),
            events,
        )
    }

    @Test
    fun `a search in flight shows loading and keeps search and back`() {
        show(
            searchState.copy(
                search = searchState.search?.copy(isLoading = true, results = emptyList()),
            ),
        )

        composeRule.onNodeWithTag(TRACK_SEARCH_FIELD_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Track on MyAnimeList").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Close search").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Searching…").assertIsDisplayed()
    }

    @Test
    fun `a failure shows as a message with the tracker's name`() {
        show(sheetState.copy(message = TrackingMessage.Failed("AniList", TrackingError.NETWORK)))

        composeRule.waitUntil { TrackingSheetEvent.MessageShown in events }
        composeRule.onNodeWithText("Could not reach AniList").assertExists()
    }

    @Test
    fun `the status dialog picks at once`() {
        show(sheetState.copy(dialog = TrackingDialog.Status(TrackerIds.ANILIST)))
        composeRule.onNodeWithTag(TACHI_CHOICE_TAG + 1).performClick()
        assertEquals(TrackingSheetEvent.StatusPicked(2), events.last())
    }

    @Test
    fun `the chapters dialog takes a typed number`() {
        show(sheetState.copy(dialog = TrackingDialog.Chapters(TrackerIds.ANILIST)))
        composeRule.onNodeWithTag(TRACKING_CHAPTERS_FIELD_TAG).performTextReplacement("20")
        composeRule.onNodeWithTag(TRACKING_DIALOG_CONFIRM_TAG).performClick()
        assertEquals(TrackingSheetEvent.ChaptersPicked(20), events.last())
    }

    @Test
    fun `remove asks whether to remove from the tracker too`() {
        show(sheetState.copy(dialog = TrackingDialog.Remove(TrackerIds.ANILIST)))
        composeRule.onNodeWithTag(TRACKING_REMOVE_ALSO_TAG).performClick()
        composeRule.onNodeWithTag(TRACKING_DIALOG_CONFIRM_TAG).performClick()
        assertEquals(TrackingSheetEvent.RemoveConfirmed(isAlsoFromService = false), events.last())
    }

    @Test
    fun `replace can keep both links`() {
        show(
            sheetState.copy(
                dialog = TrackingDialog.Replace(syncId = TrackerIds.ANILIST, resultIndex = 0, isPrivate = false),
            ),
        )
        composeRule.onNodeWithTag(TRACKING_REPLACE_KEEP_TAG).performClick()
        assertEquals(TrackingSheetEvent.ReplaceChosen(isRemovingOld = false), events.last())
    }

    private fun show(state: TrackingSheetUiState) {
        composeRule.setContent {
            SheetSample(
                state = state,
                actions = TrackingSheetActions(onEvent = { event -> events += event }),
            )
        }
    }
}
