package eu.kanade.tachiyomi.feature.manga.overlays

import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.screens.EntryActions
import eu.kanade.tachiyomi.feature.manga.screens.EntryWithCover
import eu.kanade.tachiyomi.feature.manga.screens.headerState
import eu.kanade.tachiyomi.feature.manga.state.CoverProblem
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverChoice
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryCoverOffers
import eu.kanade.tachiyomi.feature.manga.state.EntryEditEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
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
@Config(qualifiers = "w411dp-h891dp-420dpi")
class EntryCoverPanelTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<EntryEditEvent>()
    private val offers =
        EntryCoverOffers(
            covers =
                List(VOLUMES) { index ->
                    EntryCoverChoice(
                        url = "https://example.org/$index.jpg",
                        service = "AniList",
                        type = "volume",
                        index = "${index + 1}",
                    )
                },
        )

    @Test
    fun `opening the cover asks for the trackers' covers and a tap on one picks it`() {
        show(library(offers))

        composeRule.onNodeWithText("Original").assertIsSelected()
        composeRule.onNodeWithText("Vol. 2").performClick()
        composeRule.onNodeWithText("Original").performClick()

        assertEquals(
            listOf(
                EntryCoverEvent.Opened,
                EntryCoverEvent.Picked("https://example.org/1.jpg"),
                EntryCoverEvent.Restored,
            ),
            events,
        )
        composeRule.onNodeWithTag(ENTRY_COVER_VIEWER_TAG).assertExists()
    }

    @Test
    fun `the panel stays clear of the picture`() {
        show(library(offers))

        val picture =
            composeRule.onNodeWithTag(ENTRY_COVER_PICTURE_TAG, useUnmergedTree = true).getUnclippedBoundsInRoot()
        val save = composeRule.onNodeWithText("Save").getUnclippedBoundsInRoot()

        assertTrue(picture.bottom < save.top)
    }

    @Test
    fun `without covers or outside the library there is no strip`() {
        show(library(EntryCoverOffers()))
        composeRule.onNodeWithTag(ENTRY_COVER_STRIP_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Replace").assertExists()
    }

    @Test
    fun `a work outside the library keeps the source's cover`() {
        show(library(offers).copy(isFavorite = false))
        composeRule.onNodeWithTag(ENTRY_COVER_STRIP_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Replace").assertDoesNotExist()
        assertEquals(emptyList<EntryEditEvent>(), events)
    }

    @Test
    fun coverPanel() {
        capture(offers.copy(pickedUrl = "https://example.org/1.jpg", loadingUrl = "https://example.org/3.jpg"))
    }

    @Test
    fun coverPanelNoCovers() {
        capture(EntryCoverOffers(), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h740dp-420dpi", fontScale = 1.5f)
    fun coverPanelProblemPtBrFontScale() {
        capture(offers.copy(problem = CoverProblem.NOT_LOADED), darkTheme = true)
    }

    @Test
    @Config(qualifiers = "w891dp-h411dp-land-420dpi")
    fun coverPanelLandscape() {
        capture(offers, darkTheme = true)
    }

    private fun library(offers: EntryCoverOffers): EntryUiState =
        headerState().copy(isFavorite = true, coverOffers = offers)

    private fun show(
        state: EntryUiState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            EntryWithCover(
                state = state,
                actions = EntryActions(onEditEvent = { event -> events += event }),
                darkTheme = darkTheme,
            )
        }

        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        composeRule.waitForIdle()
    }

    private fun capture(
        offers: EntryCoverOffers,
        darkTheme: Boolean = false,
    ) {
        show(library(offers), darkTheme = darkTheme)
        composeRule.onRoot().captureRoboImage()
    }

    private companion object {
        const val VOLUMES = 12
    }
}
