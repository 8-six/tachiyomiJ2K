package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_SUGGESTIONS_ALL_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_SUGGESTIONS_RETRY_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_SUGGESTIONS_TAG
import eu.kanade.tachiyomi.feature.manga.components.EntrySuggestionsRow
import eu.kanade.tachiyomi.feature.manga.components.SUGGESTIONS_SKELETON_TAG
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionTarget
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.WorkRelation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
class EntrySuggestionsRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<EntrySuggestionsEvent>()
    private var opened = 0

    @Test
    fun `the row asks for suggestions once it is on screen and stays hidden without any`() {
        show(EntrySuggestions())

        assertEquals(setOf(EntrySuggestionsEvent.Shown("Blue Period")), events.toSet())
        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_TAG).assertDoesNotExist()
    }

    @Test
    fun `the row leaves no room once the search finds nothing`() {
        var suggestions by mutableStateOf(EntrySuggestions(status = EntrySuggestions.Status.LOADING))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    EntrySuggestionsRow(suggestions = suggestions, onClick = {}, onRetry = {})
                    Text("Below")
                }
            }
        }

        suggestions = EntrySuggestions(status = EntrySuggestions.Status.HIDDEN)

        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_TAG).assertDoesNotExist()
        assertEquals(0.dp, composeRule.onNodeWithText("Below").getUnclippedBoundsInRoot().top)
    }

    @Test
    fun `related works show on their own when the search finds nothing`() {
        show(loadedSuggestions().copy(status = EntrySuggestions.Status.HIDDEN, items = emptyList()))

        composeRule.onNodeWithText("Related").assertIsDisplayed()
        composeRule.onNodeWithText("Side story").assertIsDisplayed()
        composeRule.onNodeWithText("Suggestions").assertDoesNotExist()
    }

    @Test
    fun `a suggestion opens on tap`() {
        show(loadedSuggestions().copy(relations = emptyList()))
        composeRule.onNodeWithText("Ao Haru Ride").performClick()

        assertEquals(EntrySuggestionsEvent.Clicked(loadedSuggestions().items.first()), events.last())
    }

    @Test
    fun `a failed search offers a retry with the title`() {
        show(EntrySuggestions(status = EntrySuggestions.Status.FAILED))
        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_RETRY_TAG).assertIsDisplayed().performClick()

        assertEquals(EntrySuggestionsEvent.Retried("Blue Period"), events.last())
    }

    @Test
    fun `the chapters stay listed while suggestions load`() {
        show(EntrySuggestions(status = EntrySuggestions.Status.LOADING))

        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Chapter 1").assertIsDisplayed()
    }

    @Test
    fun `a failed search takes the room the search took, so the rows under it stay`() {
        var suggestions by mutableStateOf(EntrySuggestions(status = EntrySuggestions.Status.LOADING))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntrySuggestionsRow(suggestions = suggestions, onClick = {}, onRetry = {})
            }
        }

        val loading = composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_TAG).getBoundsInRoot()

        suggestions = EntrySuggestions(status = EntrySuggestions.Status.FAILED)

        assertEquals(loading.bottom, composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_TAG).getBoundsInRoot().bottom)
    }

    @Test
    fun `cards stand in for the suggestions until they arrive`() {
        var suggestions by mutableStateOf(EntrySuggestions(status = EntrySuggestions.Status.LOADING))

        composeRule.setContent { EntryWithCover(state = suggestionsEntryState(), suggestions = suggestions) }
        composeRule.onNodeWithTag(SUGGESTIONS_SKELETON_TAG).assertExists()

        suggestions = loadedSuggestions()

        composeRule.onNodeWithTag(SUGGESTIONS_SKELETON_TAG).assertDoesNotExist()
    }

    @Test
    fun `a work the library holds says so on its card`() {
        show(loadedSuggestions().copy(relations = emptyList()))

        composeRule.onNodeWithContentDescription("Honey and Clover, In library").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Ao Haru Ride").assertIsDisplayed()
    }

    @Test
    fun `related works are listed with their relation and open on tap`() {
        show(loadedSuggestions())
        composeRule.onNodeWithContentDescription("Blue Period Short Stories, Side story, In library").assertExists()
        composeRule.onNodeWithText("Side story").assertIsDisplayed()
        composeRule.onNodeWithText("Adaptation").assertIsDisplayed()
        composeRule.onNodeWithText("Blue Period (Anime)").performClick()

        assertEquals(EntrySuggestionsEvent.Clicked(loadedSuggestions().relations[1]), events.last())
    }

    @Test
    fun `related works that come late show before the suggestions`() {
        var suggestions by mutableStateOf(loadedSuggestions().copy(relations = emptyList()))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntrySuggestionsRow(suggestions = suggestions, onClick = {}, onRetry = {})
            }
        }

        suggestions = loadedSuggestions()

        val related = composeRule.onNodeWithText("Blue Period Short Stories").assertIsDisplayed()
        val suggested = composeRule.onNodeWithText("Ao Haru Ride")

        assertTrue(related.getUnclippedBoundsInRoot().left < suggested.getUnclippedBoundsInRoot().left)
    }

    @Test
    fun `a work that is both related and suggested shows once`() {
        val related = relatedWork(title = "Blue Period Next", relation = WorkRelation.SEQUEL)

        show(
            EntrySuggestions(
                status = EntrySuggestions.Status.LOADED,
                items = listOf(related.copy(relation = null)),
                relations = listOf(related),
            ),
        )

        composeRule.onAllNodesWithText("Blue Period Next").assertCountEquals(1)
        composeRule.onNodeWithText("Sequel").assertIsDisplayed()
    }

    @Test
    fun `related works keep the retry of a failed search after them`() {
        show(loadedSuggestions().copy(status = EntrySuggestions.Status.FAILED, items = emptyList()))
        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_RETRY_TAG).performScrollTo().performClick()

        assertEquals(EntrySuggestionsEvent.Retried("Blue Period"), events.last())
    }

    @Test
    fun `the arrow opens every suggestion, and only once they loaded`() {
        show(loadedSuggestions())
        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_ALL_TAG).performClick()

        assertEquals(1, opened)
    }

    @Test
    fun `no arrow while the row loads`() {
        show(EntrySuggestions(status = EntrySuggestions.Status.LOADING))

        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_ALL_TAG).assertDoesNotExist()
    }

    private fun show(suggestions: EntrySuggestions) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(
                    state = suggestionsEntryState(),
                    actions =
                        EntryActions(
                            onSuggestionsEvent = { event -> events += event },
                            onSuggestionsOpen = { opened++ },
                        ),
                    suggestions = suggestions,
                )
            }
        }

        composeRule.waitForIdle()
    }
}

internal fun suggestionsEntryState() =
    headerState().copy(
        header = sampleHeader(description = ""),
        chapters =
            listOf(
                EntryChapterRow(
                    path = "/1",
                    title = "Chapter 1",
                    isRead = false,
                    position = 0,
                ),
            ),
    )

internal fun loadedSuggestions(): EntrySuggestions =
    EntrySuggestions(
        status = EntrySuggestions.Status.LOADED,
        items =
            listOf("Ao Haru Ride", "Honey and Clover", "Kimi ni Todoke", "Nodame Cantabile").map { title ->
                EntrySuggestion(
                    title = title,
                    target =
                        EntrySuggestionTarget
                            .Work(key = WorkKey(sourceId = 1L, path = "/$title"), kind = MediaKind.MANGA),
                    thumbnailUrl = "cover://$title",
                    isInLibrary = title == "Honey and Clover",
                )
            },
        relations =
            listOf(
                relatedWork("Blue Period Short Stories", WorkRelation.SIDE_STORY, isInLibrary = true),
                relatedWork("Blue Period (Anime)", WorkRelation.ADAPTATION),
                relatedWork("Blue Period Next", WorkRelation.SEQUEL),
            ),
        isRowToggleable = true,
    )

internal fun relatedWork(
    title: String,
    relation: WorkRelation,
    isInLibrary: Boolean = false,
): EntrySuggestion =
    EntrySuggestion(
        title = title,
        target = EntrySuggestionTarget.Tracker(trackerId = 2, mediaId = title.length.toLong()),
        thumbnailUrl = "cover://$title",
        relation = relation,
        isInLibrary = isInLibrary,
    )
