package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.domain.chapter.ScanlatorEdit
import eu.kanade.tachiyomi.domain.library.SmartMergeMode
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterFilter
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings
import eu.kanade.tachiyomi.feature.manga.state.EntryScanlators
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestions
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionsEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntryFilterMenuTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<EntryListEvent>()
    private val suggestionEvents = mutableListOf<EntrySuggestionsEvent>()

    @Test
    fun `the sort entries send the chosen order and turn the active one`() {
        open(EntryListSettings())
        item("Upload date").performClick()
        item("Source order").performClick()

        assertEquals(
            listOf(
                EntryListEvent.SortChanged(sort = ChapterSortOrder.UPLOAD_DATE, isDescending = true),
                EntryListEvent.SortChanged(sort = ChapterSortOrder.SOURCE, isDescending = false),
            ),
            events,
        )
    }

    @Test
    fun `the active order says its direction`() {
        open(EntryListSettings())

        item("Source order")
            .assertIsSelected()
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Descending"))
        item("Upload date").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun `filters go from off to only these to all but these, and name what they show`() {
        open(
            EntryListSettings(
                shown = ChapterListSettings(unread = ChapterTriState.INCLUDE, bookmarked = ChapterTriState.EXCLUDE),
            ),
        )
        item("Unread").assertIsOn().performClick()
        item("Downloaded").assertIsOff().performClick()
        item("Not bookmarked").assertIsOn().performClick()

        assertEquals(
            listOf(
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.UNREAD, state = ChapterTriState.EXCLUDE),
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.DOWNLOADED, state = ChapterTriState.INCLUDE),
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.BOOKMARKED, state = ChapterTriState.ANY),
            ),
            events,
        )
    }

    @Test
    fun `the list page switches titles, hidden chapters and the suggestions`() {
        open(EntryListSettings())
        item("In the list").performClick()
        item("Hide chapter titles").assertIsOff().performClick()
        item("Show hidden chapters").assertIsOff().performClick()
        item("Show suggestions").assertIsOn().performClick()

        assertEquals(listOf(EntryListEvent.TitlesHidden(true), EntryListEvent.HiddenShown(true)), events)
        assertEquals(listOf<EntrySuggestionsEvent>(EntrySuggestionsEvent.RowToggled(false)), suggestionEvents)
    }

    @Test
    fun `a scanlator is hidden from the menu, keeping the priority and the merge mode`() {
        open(EntryListSettings())
        item("Scanlators").performClick()
        item("Official").assertIsOff()
        item("Ao Scans").assertIsOn().performClick()

        assertEquals(
            listOf<EntryListEvent>(
                EntryListEvent.ScanlatorsSaved(
                    ScanlatorEdit(
                        mergeMode = SmartMergeMode.ENABLED,
                        priority = null,
                        hidden = setOf("Official", "Ao Scans"),
                    ),
                ),
            ),
            events,
        )
    }

    @Test
    fun `the order of the scanlators opens their dialog`() {
        open(EntryListSettings())
        item("Scanlators").performClick()
        item("Priority and merging").performClick()

        composeRule.onNodeWithTag(ENTRY_SCANLATOR_DIALOG_TAG).assertExists()
    }

    @Test
    fun `the defaults offer only what the work has of its own`() {
        open(EntryListSettings(isLocalFilter = true))
        item("Default").performClick()
        composeRule.onNodeWithText("Order").assertDoesNotExist()
        item("Reset to default").performClick()

        assertEquals(listOf<EntryListEvent>(EntryListEvent.FiltersReset), events)
    }

    @Test
    fun `pages with nothing to offer are left out`() {
        open(EntryListSettings(), scanlators = EntryScanlators(), suggestions = EntrySuggestions())

        composeRule.onNodeWithText("Scanlators").assertDoesNotExist()
        composeRule.onNodeWithText("Default").assertDoesNotExist()
        item("In the list").performClick()
        composeRule.onNodeWithText("Show suggestions").assertDoesNotExist()
    }

    @Test
    fun light() {
        open(EntryListSettings(isLocalSort = true))
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-night-450dpi", fontScale = 0.85f)
    fun darkPtBrFiltered() {
        open(
            EntryListSettings(
                shown = ChapterListSettings(sort = ChapterSortOrder.NUMBER, unread = ChapterTriState.INCLUDE),
                isLocalSort = true,
                isLocalFilter = true,
            ),
            darkTheme = true,
        )
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h800dp-420dpi", fontScale = 1.3f)
    fun ptBrFontScale() {
        open(EntryListSettings(isLocalSort = true))
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun scanlatorsPtBr() {
        open(EntryListSettings())
        item("Scanlators").performSemanticsAction(SemanticsActions.OnClick)
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun defaultsPtBr() {
        open(EntryListSettings(isLocalSort = true, isLocalFilter = true))
        item("Padrão").performSemanticsAction(SemanticsActions.OnClick)
        capture()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun listPtBr() {
        open(EntryListSettings())
        item("Na lista").performSemanticsAction(SemanticsActions.OnClick)
        capture()
    }

    // The page of the menu grows into place, and a capture before that shows the last one.
    private fun capture() {
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        composeRule.waitForIdle()
        captureScreenRoboImage()
    }

    // The page behind the menu can show the same words.
    private fun item(label: String) = composeRule.onNode(hasText(label) and hasAnyAncestor(isPopup()))

    private fun open(
        settings: EntryListSettings,
        scanlators: EntryScanlators =
            EntryScanlators(
                order = listOf("Kodansha Comics", "Ao Scans", "Official"),
                hidden = setOf("Official"),
                mergeMode = SmartMergeMode.ENABLED,
            ),
        suggestions: EntrySuggestions = EntrySuggestions(isRowToggleable = true),
        darkTheme: Boolean = false,
    ) {
        val isFiltered = settings.shown.unread == ChapterTriState.INCLUDE
        val page = fullPage()
        val state: EntryUiState =
            page.copy(
                header = sampleHeader(),
                chapters = if (isFiltered) page.chapters.filterNot { row -> row.isRead } else page.chapters,
                filteredOut = if (isFiltered) page.chapters.count { row -> row.isRead } else 0,
                listSettings = settings,
                scanlators = scanlators,
            )

        composeRule.setContent {
            EntryWithCover(
                state = state,
                actions =
                    EntryActions(
                        onListEvent = { events += it },
                        onSuggestionsEvent = { if (it is EntrySuggestionsEvent.RowToggled) suggestionEvents += it },
                    ),
                darkTheme = darkTheme,
                suggestions = suggestions,
            )
        }

        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
        // A touch leaves a ripple, which runs on the real clock and changes the images.
        composeRule.onNodeWithTag(ENTRY_FILTER_BUTTON_TAG).performSemanticsAction(SemanticsActions.OnClick)
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
    }
}
