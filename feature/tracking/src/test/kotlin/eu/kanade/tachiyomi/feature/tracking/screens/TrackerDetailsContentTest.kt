package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.core.ui.components.TACHI_CHOICE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_PRIORITY_HANDLE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.TRACKER_PRIORITY_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_DETAILS_FIELD_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_DETAILS_RESTORE_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_DETAILS_SAVE_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_USED_TAG
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSwitch
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h800dp-450dpi", fontScale = 0.85f)
class TrackerDetailsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<TrackerDetailsEvent>()

    @Test
    fun `switches and pickers send their events`() {
        show(TrackerDetailsUiState())
        composeRule.onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsSwitch.AUTO_SYNC.name).performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.FIELDS.name).performClick()
        composeRule
            .onNode(hasScrollAction())
            .performScrollToNode(hasTestTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.MIN_TAG_RANK.name))
        composeRule.onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.MIN_TAG_RANK.name).performClick()

        assertEquals(
            listOf(
                TrackerDetailsEvent.Toggled(TrackerDetailsSwitch.AUTO_SYNC, isEnabled = true),
                TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.FIELDS),
                TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.MIN_TAG_RANK),
            ),
            events,
        )
    }

    @Test
    fun `the fields picker saves what is ticked`() {
        show(
            TrackerDetailsUiState(
                settings = TrackerDetailsSettings(fields = setOf("title", "cover")),
                dialog = TrackerDetailsDialog.FIELDS,
            ),
        )
        composeRule.onNodeWithTag(TRACKER_DETAILS_FIELD_TAG + "cover").performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_FIELD_TAG + "tags").performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        assertEquals(listOf(TrackerDetailsEvent.FieldsPicked(setOf("title", "tags"))), events)
    }

    @Test
    fun `a tracker's row says what it provides and its dialog saves that`() {
        val state = trackersUsed
        val shown = mutableStateOf(state)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackerDetailsContent(state = shown.value, onEvent = { events += it }, onBack = {})
            }
        }

        scrollToTracker(TrackerIds.KITSU)
        composeRule.onNodeWithText("Title, Cover").assertExists()
        composeRule.onNodeWithText("Not used").assertExists()
        composeRule.onNodeWithTag(TRACKER_PRIORITY_TAG + TrackerIds.KITSU).performClick()
        shown.value = state.copy(dialog = TrackerDetailsDialog.TRACKER, openTracker = TrackerIds.KITSU)
        composeRule.onNodeWithTag(TRACKER_DETAILS_FIELD_TAG + "cover").performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        assertEquals(
            listOf(
                TrackerDetailsEvent.TrackerOpened(TrackerIds.KITSU),
                TrackerDetailsEvent.TrackerSaved(TrackerIds.KITSU, isUsed = true, fields = setOf("title")),
            ),
            events,
        )
    }

    @Test
    fun `a tracker in use needs a detail and one turned off needs none`() {
        show(
            trackersUsed.copy(
                settings = trackersUsed.settings.copy(trackerFields = mapOf(TrackerIds.KITSU to setOf("title"))),
                dialog = TrackerDetailsDialog.TRACKER,
                openTracker = TrackerIds.KITSU,
            ),
        )
        composeRule.onNodeWithTag(TRACKER_DETAILS_FIELD_TAG + "title").performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(TRACKER_USED_TAG).performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_FIELD_TAG + "title").assertIsNotEnabled()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        assertEquals(
            listOf(TrackerDetailsEvent.TrackerSaved(TrackerIds.KITSU, isUsed = false, fields = emptySet())),
            events,
        )
    }

    @Test
    fun `trackers are reordered by their handle and by a screen reader`() {
        show(trackersUsed)
        scrollToTracker(TrackerIds.ANILIST)

        val handle = composeRule.onNodeWithTag(TRACKER_PRIORITY_HANDLE_TAG + TrackerIds.ANILIST, useUnmergedTree = true)

        handle.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        handle.performTouchInput { swipeDown(startY = centerY, endY = centerY + height * 1.5f, durationMillis = 400) }
        composeRule.waitForIdle()

        val actions =
            composeRule
                .onNode(hasAnyDescendant(hasTestTag(TRACKER_PRIORITY_TAG + TrackerIds.KITSU)) and moves)
                .fetchSemanticsNode()
                .config[SemanticsActions.CustomActions]

        assertEquals(listOf("Move down"), actions.map { it.label })
        composeRule.runOnIdle { actions.single().action() }

        assertEquals(
            listOf(listOf(TrackerIds.KITSU, TrackerIds.ANILIST), listOf(TrackerIds.ANILIST, TrackerIds.KITSU)),
            events.map { event -> (event as TrackerDetailsEvent.OrderSaved).items.map { it.key.toInt() } },
        )
    }

    @Test
    fun `short choices are picked on the card`() {
        show(TrackerDetailsUiState())
        composeRule.onNodeWithText("Keep").performScrollTo().performClick()

        assertEquals(listOf(TrackerDetailsEvent.TagsModePicked(MetadataApply.TAGS_ADD)), events)
    }

    @Test
    fun `a changed page offers its defaults back, after a question`() {
        val changed = TrackerDetailsUiState(settings = TrackerDetailsSettings(fields = setOf("title")))
        val shown = mutableStateOf(changed)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackerDetailsContent(state = shown.value, onEvent = { events += it }, onBack = {})
            }
        }

        composeRule.onNodeWithContentDescription("Restore default").performClick()
        shown.value = changed.copy(dialog = TrackerDetailsDialog.RESTORE)
        composeRule.onNodeWithTag(TRACKER_DETAILS_RESTORE_TAG).performClick()

        assertEquals(
            listOf(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.RESTORE), TrackerDetailsEvent.Restored),
            events,
        )
    }

    @Test
    fun `untouched settings have nothing to restore`() {
        show(TrackerDetailsUiState(settings = TrackerDetailsSettings(trackerFields = mapOf(1 to emptySet()))))

        composeRule.onNodeWithContentDescription("Restore default").assertDoesNotExist()
    }

    @Test
    fun `the tag relevance picker lists steps of ten percent`() {
        show(TrackerDetailsUiState(dialog = TrackerDetailsDialog.MIN_TAG_RANK))
        composeRule.onNodeWithText("90%").assertExists()
        composeRule.onNodeWithTag(TACHI_CHOICE_TAG + 3).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(TrackerDetailsEvent.MinTagRankPicked(30)), events)
    }

    @Test
    fun `the tracking settings open the tracker details`() {
        var isOpened = false

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackersContent(
                    state = trackersState,
                    onEvent = {},
                    onBack = {},
                    onDetailsClick = { isOpened = true },
                )
            }
        }

        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(TRACKERS_DETAILS_TAG))
        composeRule.onNodeWithTag(TRACKERS_DETAILS_TAG).performClick()

        assertTrue(isOpened)
    }

    private fun scrollToTracker(syncId: Int) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(TRACKER_PRIORITY_TAG + syncId))
    }

    private fun show(state: TrackerDetailsUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackerDetailsContent(state = state, onEvent = { events += it }, onBack = {})
            }
        }
    }

    private companion object {
        val moves = SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)

        // AniList first and turned off, then Kitsu, which may provide two details.
        val trackersUsed =
            TrackerDetailsUiState(
                settings =
                    TrackerDetailsSettings(
                        orders =
                            mapOf(
                                TrackerDetailsOrder.TRACKERS to
                                    listOf(
                                        OrderedSelection.Item("${TrackerIds.ANILIST}", isEnabled = false),
                                        OrderedSelection.Item("${TrackerIds.KITSU}", isEnabled = true),
                                    ),
                            ),
                        trackerFields = mapOf(TrackerIds.KITSU to setOf("title", "cover")),
                    ),
                trackerNames = mapOf("${TrackerIds.KITSU}" to "Kitsu", "${TrackerIds.ANILIST}" to "AniList"),
            )
    }
}
