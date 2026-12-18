package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_SUGGESTIONS_RETRY_TAG
import eu.kanade.tachiyomi.feature.manga.components.ENTRY_SUGGESTIONS_TAG
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h900dp-xhdpi")
class EntrySuggestionsRowTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<EntrySuggestionsEvent>()

    @Test
    fun `the row asks for suggestions once it is on screen and stays hidden without any`() {
        show(EntrySuggestions())

        assertEquals(setOf(EntrySuggestionsEvent.Shown("Blue Period")), events.toSet())
        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_TAG).assertDoesNotExist()
    }

    @Test
    fun `a suggestion opens on tap`() {
        show(loadedSuggestions())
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

    private fun show(suggestions: EntrySuggestions) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(
                    state = suggestionsEntryState(),
                    actions = EntryActions(onSuggestionsEvent = { event -> events += event }),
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
                    key = WorkKey(sourceId = 1L, path = "/$title"),
                    title = title,
                    kind = MediaKind.MANGA,
                    thumbnailUrl = "cover://$title",
                )
            },
    )
