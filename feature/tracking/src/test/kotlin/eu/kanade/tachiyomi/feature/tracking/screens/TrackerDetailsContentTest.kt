package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.TrackerIds
import eu.kanade.tachiyomi.core.track.metadata.MetadataApply
import eu.kanade.tachiyomi.core.ui.components.TACHI_CHOICE_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_DETAILS_FIELD_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_DETAILS_SAVE_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_FIELDS_TAG
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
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
    fun `details by tracker lists the trackers in use and saves one`() {
        val state =
            TrackerDetailsUiState(
                settings = TrackerDetailsSettings(trackerFields = mapOf(TrackerIds.KITSU to setOf("title", "cover"))),
                dialog = TrackerDetailsDialog.TRACKER_FIELDS,
                trackerNames = mapOf("${TrackerIds.KITSU}" to "Kitsu", "${TrackerIds.ANILIST}" to "AniList"),
            )
        val shown = mutableStateOf(state)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackerDetailsContent(state = shown.value, onEvent = { events += it }, onBack = {})
            }
        }

        composeRule.onNodeWithText("Title, Cover").assertExists()
        composeRule.onNodeWithTag(TRACKER_FIELDS_TAG + TrackerIds.KITSU).performClick()
        shown.value = state.copy(fieldsTracker = TrackerIds.KITSU)
        composeRule.onNodeWithText("Details from Kitsu").assertExists()
        composeRule.onNodeWithTag(TRACKER_DETAILS_FIELD_TAG + "cover").performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        assertEquals(
            listOf(
                TrackerDetailsEvent.TrackerFieldsOpened(TrackerIds.KITSU),
                TrackerDetailsEvent.TrackerFieldsPicked(TrackerIds.KITSU, setOf("title")),
            ),
            events,
        )
    }

    @Test
    fun `short choices are picked on the card`() {
        show(TrackerDetailsUiState())
        composeRule.onNodeWithText("Keep").performScrollTo().performClick()

        assertEquals(listOf(TrackerDetailsEvent.TagsModePicked(MetadataApply.TAGS_ADD)), events)
    }

    @Test
    fun `changed rows go back to their defaults`() {
        show(
            TrackerDetailsUiState(
                settings =
                    TrackerDetailsSettings(
                        enabled = TrackerDetailsSettings().enabled + TrackerDetailsSwitch.AUTO_SYNC,
                        fields = setOf("title"),
                        tagsMode = MetadataApply.TAGS_ADD,
                    ),
            ),
        )
        restore("Off")
        restore("All")
        restore("Replace")

        assertEquals(
            listOf(
                TrackerDetailsEvent.Toggled(TrackerDetailsSwitch.AUTO_SYNC, isEnabled = false),
                TrackerDetailsEvent.FieldsPicked(emptySet()),
                TrackerDetailsEvent.TagsModePicked(MetadataApply.TAGS_REPLACE),
            ),
            events,
        )
    }

    @Test
    fun `untouched settings show no restore button`() {
        show(TrackerDetailsUiState())

        composeRule
            .onAllNodesWithContentDescription("Restore default", substring = true)
            .assertCountEquals(0)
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

    private fun restore(defaultLabel: String) {
        composeRule
            .onNodeWithContentDescription("Restore default: $defaultLabel")
            .performScrollTo()
            .performClick()
    }

    private fun show(state: TrackerDetailsUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackerDetailsContent(state = state, onEvent = { events += it }, onBack = {})
            }
        }
    }
}
