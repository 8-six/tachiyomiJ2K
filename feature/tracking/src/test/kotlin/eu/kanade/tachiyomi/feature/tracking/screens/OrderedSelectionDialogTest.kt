package eu.kanade.tachiyomi.feature.tracking.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions.Companion.TITLE_ENGLISH
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions.Companion.TITLE_NATIVE
import eu.kanade.tachiyomi.core.track.metadata.MetadataOptions.Companion.TITLE_ROMAJI
import eu.kanade.tachiyomi.core.track.metadata.OrderedSelection
import eu.kanade.tachiyomi.feature.tracking.components.ORDERED_SELECTION_HANDLE_TAG
import eu.kanade.tachiyomi.feature.tracking.components.ORDERED_SELECTION_ROW_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.ORDERED_SELECTION_RESET_TAG
import eu.kanade.tachiyomi.feature.tracking.overlays.TRACKER_DETAILS_SAVE_TAG
import eu.kanade.tachiyomi.feature.tracking.state.MangaBakaDetails
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsDialog
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsEvent
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsOrder
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsSettings
import eu.kanade.tachiyomi.feature.tracking.state.TrackerDetailsUiState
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
class OrderedSelectionDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<TrackerDetailsEvent>()

    private val titles =
        listOf(
            OrderedSelection.Item(TITLE_ENGLISH, isEnabled = true),
            OrderedSelection.Item(TITLE_ROMAJI, isEnabled = true),
            OrderedSelection.Item(TITLE_NATIVE, isEnabled = false),
        )

    private val titleDialog =
        TrackerDetailsUiState(
            settings = TrackerDetailsSettings(orders = mapOf(TrackerDetailsOrder.TITLES to titles)),
            dialog = TrackerDetailsDialog.TITLE_ORDER,
        )

    @Test
    fun `move actions and switches change the list, which Save sends`() {
        show(titleDialog)

        // Screen readers move a row with its custom actions; the first row can only go down.
        val first = composeRule.onNodeWithTag(ORDERED_SELECTION_ROW_TAG + TITLE_ENGLISH)
        val actions = first.fetchSemanticsNode().config[SemanticsActions.CustomActions]

        assertEquals(listOf("Move down"), actions.map { it.label })
        composeRule.runOnIdle { actions.single().action() }
        composeRule.onNodeWithTag(ORDERED_SELECTION_ROW_TAG + TITLE_NATIVE).performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        assertEquals(
            listOf(
                TrackerDetailsEvent.OrderSaved(
                    TrackerDetailsOrder.TITLES,
                    listOf(titles[1], titles[0], titles[2].copy(isEnabled = true)),
                ),
            ),
            events,
        )
    }

    @Test
    fun `dragging a handle past half a row moves the row`() {
        show(titleDialog)

        val handle = composeRule.onNodeWithTag(ORDERED_SELECTION_HANDLE_TAG + TITLE_ENGLISH, useUnmergedTree = true)

        handle.assertWidthIsAtLeast(48.dp).assertHeightIsAtLeast(48.dp)
        handle.performTouchInput { swipeDown(startY = centerY, endY = centerY + height * 1.5f, durationMillis = 400) }
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        val saved = (events.single() as TrackerDetailsEvent.OrderSaved).items

        assertEquals(listOf(TITLE_ROMAJI, TITLE_ENGLISH, TITLE_NATIVE), saved.map { it.key })
    }

    @Test
    fun `the last entry on can't be turned off and Reset puts the defaults back`() {
        val oneOn = titles.mapIndexed { index, item -> item.copy(isEnabled = index == 0) }

        show(
            titleDialog.copy(
                settings = titleDialog.settings.copy(orders = mapOf(TrackerDetailsOrder.TITLES to oneOn)),
            ),
        )

        composeRule.onNodeWithTag(ORDERED_SELECTION_ROW_TAG + TITLE_ENGLISH).assertIsNotEnabled()
        composeRule.onNodeWithTag(ORDERED_SELECTION_RESET_TAG).performClick()
        composeRule.onNodeWithTag(TRACKER_DETAILS_SAVE_TAG).performClick()

        val defaults = TrackerDetailsSettings().orderDefaults.getValue(TrackerDetailsOrder.TITLES)

        assertEquals(listOf(TrackerDetailsEvent.OrderSaved(TrackerDetailsOrder.TITLES, defaults)), events)
    }

    @Test
    fun `the MangaBaka cover filters only show while an extra cover is used`() {
        show(TrackerDetailsUiState())
        scrollTo(TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES)
        composeRule
            .onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.MANGABAKA_COVER_TYPE.name)
            .assertExists()
    }

    @Test
    fun `the main MangaBaka cover hides the cover filters`() {
        show(
            TrackerDetailsUiState(
                settings =
                    TrackerDetailsSettings(
                        mangaBaka = MangaBakaDetails(coverMode = MangaBakaMetadataOptions.COVER_DEFAULT),
                    ),
            ),
        )
        scrollTo(TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES)
        composeRule
            .onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.MANGABAKA_COVER_TYPE.name)
            .assertDoesNotExist()
        composeRule
            .onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES.name)
            .performClick()

        assertEquals(
            listOf(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.MANGABAKA_TAG_CATEGORIES)),
            events,
        )
    }

    @Test
    fun `order rows summarize what is on and open their dialog`() {
        show(TrackerDetailsUiState(trackerNames = mapOf("2" to "AniList")))
        scrollTo(TrackerDetailsDialog.TRACKER_ORDER)

        val row = composeRule.onNodeWithTag(TRACKER_DETAILS_ROW_TAG + TrackerDetailsDialog.TRACKER_ORDER.name)
        val text =
            row
                .fetchSemanticsNode()
                .config[SemanticsProperties.Text]
                .joinToString { it.text }

        assertEquals(true, text.contains("AniList"))
        row.performClick()
        assertEquals(listOf(TrackerDetailsEvent.DialogOpened(TrackerDetailsDialog.TRACKER_ORDER)), events)
    }

    private fun scrollTo(dialog: TrackerDetailsDialog) {
        composeRule.onNode(hasScrollAction()).performScrollToNode(hasTestTag(TRACKER_DETAILS_ROW_TAG + dialog.name))
    }

    private fun show(state: TrackerDetailsUiState) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TrackerDetailsContent(state = state, onEvent = { events += it }, onBack = {})
            }
        }
    }
}
