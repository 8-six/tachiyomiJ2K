package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.doubleClick
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.font.FontWeight
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.markup.MarkupParser
import eu.kanade.tachiyomi.core.ui.markup.MarkupText
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_COVER_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_DESCRIPTION_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_DESCRIPTION_TOGGLE_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_FAVORITE_BUTTON_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_TRACKING_BUTTON_TAG
import eu.kanade.tachiyomi.feature.manga.components.entryGenreTag
import eu.kanade.tachiyomi.feature.manga.overlays.ENTRY_COVER_VIEWER_TAG
import eu.kanade.tachiyomi.feature.manga.state.EntryCover
import eu.kanade.tachiyomi.feature.manga.state.EntryHeader
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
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
class EntryHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<EntryWorkEvent>()

    @Test
    fun `the header shows the work's details`() {
        show(headerState())

        composeRule.onNodeWithText("Tsubasa Yamaguchi").assertExists()
        composeRule.onNodeWithText("Ongoing").assertExists()
        composeRule.onNodeWithText("MangaDex").assertExists()
        composeRule.onNodeWithText("Drama").assertExists()
        composeRule.onNodeWithText("An art student finds painting.").assertExists()
        composeRule.onNodeWithText("0 chapters").assertExists()
    }

    @Test
    fun `a merged work names its sources, and a tap opens them`() {
        var opened = 0

        composeRule.setContent {
            EntryWithCover(
                state = headerState(),
                actions =
                    EntryActions(
                        merge =
                            EntryMerge(isMerged = true, sourceNames = "MangaDex, ComicK", onClick = { opened++ }),
                    ),
            )
        }

        composeRule.onNodeWithText("MangaDex").assertDoesNotExist()
        composeRule.onNodeWithText("MangaDex, ComicK").performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `a missing source and description say so`() {
        show(headerState(header = EntryHeader(isLocal = true)))

        composeRule.onNodeWithText("Source not installed").assertExists()
        composeRule.onNodeWithText("No description").assertExists()
        composeRule.onNodeWithText("WebView").assertDoesNotExist()
        composeRule.onNodeWithText("Share").assertDoesNotExist()
    }

    @Test
    fun `the favorite button adds, or opens J2K's menu once in the library`() {
        show(headerState(isFavorite = false))
        composeRule.onNodeWithText("Add to library").performClick()
        composeRule.onNodeWithTag(ENTRY_FAVORITE_BUTTON_TAG).performTouchInput { longClick() }

        assertEquals(listOf(EntryWorkEvent.FavoriteToggled, EntryWorkEvent.CategoriesEditOpened), events)
    }

    @Test
    fun `the menu of a work in the library removes it or edits its categories`() {
        show(headerState())
        composeRule.onNodeWithText("In library").performClick()
        composeRule.onNodeWithText("Edit categories").performClick()
        composeRule.onNodeWithText("In library").performClick()
        composeRule.onNodeWithText("Remove from library").performClick()

        assertEquals(listOf(EntryWorkEvent.CategoriesEditOpened, EntryWorkEvent.FavoriteToggled), events)
    }

    @Test
    fun `a folded description keeps its line breaks and styles`() {
        val description = MarkupParser.parse(raw = "**One**\n\nTwo", withImages = false)

        show(headerState(header = sampleHeader().copy(description = description)))

        val shown =
            composeRule
                .onNodeWithTag(ENTRY_DESCRIPTION_TAG)
                .fetchSemanticsNode()
                .config[SemanticsProperties.Text]
                .single()

        assertEquals("One\n\nTwo", shown.text)
        val style = shown.spanStyles.single().item

        assertEquals(FontWeight.Bold, style.fontWeight)
    }

    @Test
    fun `browser, share and the description toggle send their events`() {
        show(headerState())
        composeRule.onNodeWithText("WebView").performClick()
        composeRule.onNodeWithText("Share").performClick()
        composeRule.onNodeWithTag(ENTRY_DESCRIPTION_TOGGLE_TAG).performClick()

        assertEquals(
            listOf(EntryWorkEvent.OpenedInBrowser, EntryWorkEvent.Shared, EntryWorkEvent.DescriptionToggled),
            events,
        )
    }

    @Test
    fun `a genre searches its source on tap and every source on long press`() {
        val searches = mutableListOf<Pair<String, Boolean>>()

        composeRule.setContent {
            EntryWithCover(
                state = headerState(),
                actions = EntryActions(onGenreSearch = { genre, isGlobal -> searches += genre to isGlobal }),
            )
        }

        composeRule.onNodeWithTag(entryGenreTag("Drama")).performClick()
        composeRule.onNodeWithTag(entryGenreTag("Drama")).performTouchInput { longClick() }

        assertEquals(listOf("Drama" to false, "Drama" to true), searches)
    }

    @Test
    fun `the tracking button shows how many trackers link the work and opens the sheet`() {
        var opened = 0

        composeRule.setContent {
            EntryWithCover(
                state = headerState(),
                actions = EntryActions(tracking = EntryTracking(linkedCount = 2, onClick = { opened++ })),
            )
        }

        composeRule.onNodeWithText("Tracking").assertDoesNotExist()
        composeRule.onNodeWithText("Tracked").assertExists()
        composeRule
            .onNodeWithTag(ENTRY_TRACKING_BUTTON_TAG)
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Linked on 2 trackers"))
            .performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `without trackers the button reads Tracking`() {
        composeRule.setContent {
            EntryWithCover(state = headerState(), actions = EntryActions(tracking = EntryTracking()))
        }

        composeRule.onNodeWithText("Tracking").assertExists()
        composeRule.onNodeWithText("Tracked").assertDoesNotExist()
    }

    @Test
    fun `the tracking button is hidden when the app passes none`() {
        show(headerState())
        composeRule.onNodeWithTag(ENTRY_TRACKING_BUTTON_TAG).assertDoesNotExist()
    }

    @Test
    fun `tapping the cover opens it whole, and close leaves`() {
        show(headerState())
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        composeRule.onNodeWithTag(ENTRY_COVER_VIEWER_TAG).assertExists()
        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.onNodeWithTag(ENTRY_COVER_VIEWER_TAG).assertDoesNotExist()
    }

    @Test
    fun `a double tap zooms the whole cover and a single tap closes it`() {
        show(headerState())
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        val picture =
            composeRule.onNode(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription) and
                    hasAnyAncestor(hasTestTag(ENTRY_COVER_VIEWER_TAG)),
                useUnmergedTree = true,
            )

        picture.performTouchInput { doubleClick() }

        picture.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Zoom 250%"))
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_WAIT_MILLIS)
        picture.performTouchInput { click() }
        composeRule.mainClock.advanceTimeBy(DOUBLE_TAP_WAIT_MILLIS)
        composeRule.onNodeWithTag(ENTRY_COVER_VIEWER_TAG).assertDoesNotExist()
    }

    @Test
    fun `a long press on the whole cover offers to copy it`() {
        show(headerState())
        composeRule.onNodeWithTag(ENTRY_COVER_TAG).performClick()
        val picture =
            composeRule.onNode(
                SemanticsMatcher.keyIsDefined(SemanticsProperties.StateDescription) and
                    hasAnyAncestor(hasTestTag(ENTRY_COVER_VIEWER_TAG)),
                useUnmergedTree = true,
            )

        picture.performTouchInput { longClick() }

        composeRule.onNodeWithText("Copy cover").assertExists()
    }

    private fun show(state: EntryUiState) {
        composeRule.setContent {
            EntryWithCover(state = state, actions = EntryActions(onWorkEvent = { event -> events += event }))
        }
    }
}

internal fun headerState(
    isFavorite: Boolean = true,
    header: EntryHeader = sampleHeader(),
): EntryUiState = EntryUiState(isLoading = false, title = "Blue Period", isFavorite = isFavorite, header = header)

internal fun sampleHeader(description: String = "An art student finds painting."): EntryHeader =
    EntryHeader(
        cover = EntryCover(key = WorkKey(sourceId = 1L, path = "/blue"), url = "https://example.org/blue.jpg"),
        author = "Tsubasa Yamaguchi",
        status = PublicationStatus.ONGOING,
        sourceName = "MangaDex",
        genres = listOf("Drama", "School", "Art", "Seinen", "Slice of life"),
        description = MarkupText(text = description),
        hasCategories = true,
    )

private const val DOUBLE_TAP_WAIT_MILLIS = 1_000L
