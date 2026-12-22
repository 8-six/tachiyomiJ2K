package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.material3.Surface
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.chapter.ChapterListSettings
import eu.kanade.tachiyomi.domain.chapter.ChapterSortOrder
import eu.kanade.tachiyomi.domain.chapter.ChapterTriState
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterFilter
import eu.kanade.tachiyomi.feature.manga.state.EntryListEvent
import eu.kanade.tachiyomi.feature.manga.state.EntryListSettings
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h900dp-450dpi", fontScale = 0.85f)
class EntryListSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sortControlsSendTheChosenOrder() {
        val events = show(EntryListSettings())

        composeRule.onNodeWithText("By upload date").performClick()
        composeRule.onNodeWithText("By source").performClick()

        assertEquals(
            listOf(
                EntryListEvent.SortChanged(sort = ChapterSortOrder.UPLOAD_DATE, isDescending = true),
                EntryListEvent.SortChanged(sort = ChapterSortOrder.SOURCE, isDescending = false),
            ),
            events,
        )
    }

    @Test
    fun theActiveOrderSaysItsDirection() {
        show(EntryListSettings())

        composeRule
            .onNodeWithText("By source")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Descending"))
        composeRule
            .onNodeWithText("By upload date")
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.StateDescription))
    }

    @Test
    fun filterBoxesCycleThroughTheirThreeStates() {
        val events =
            show(
                EntryListSettings(
                    shown = ChapterListSettings(unread = ChapterTriState.INCLUDE, bookmarked = ChapterTriState.EXCLUDE),
                ),
            )

        composeRule.onNodeWithText("Unread").performClick()
        composeRule.onNodeWithText("Downloaded").performClick()
        composeRule.onNodeWithText("Bookmarked").performClick()
        composeRule.onNodeWithText("Hide chapter titles").performClick()

        assertEquals(
            listOf(
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.UNREAD, state = ChapterTriState.EXCLUDE),
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.DOWNLOADED, state = ChapterTriState.INCLUDE),
                EntryListEvent.FilterChanged(filter = EntryChapterFilter.BOOKMARKED, state = ChapterTriState.ANY),
                EntryListEvent.TitlesHidden(isHidden = true),
            ),
            events,
        )
    }

    @Test
    fun ownChoicesOfferSetAsDefaultAndReset() {
        val events = show(EntryListSettings(isLocalFilter = true))

        composeRule.onNodeWithText("Set as default").performClick()
        composeRule.onNodeWithText("Reset to default").performClick()

        assertEquals(listOf(EntryListEvent.FiltersSetAsDefault, EntryListEvent.FiltersReset), events)
    }

    @Test
    fun theSuggestionsSwitchShowsOrHidesTheRow() {
        val switched = mutableListOf<Boolean>()

        show(EntryListSettings(), suggestionsSwitch = EntrySuggestionsSwitch(isChecked = true) { switched += it })
        composeRule
            .onNodeWithTag(ENTRY_SUGGESTIONS_SWITCH_TAG)
            .assertIsOn()
            .performClick()

        assertEquals(listOf(false), switched)
    }

    @Test
    fun theSwitchAndTheScanlatorsAreLeftOutWhereTheyDoNotApply() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryListSheetContent(settings = EntryListSettings(), onEvent = {}, onScanlators = null)
            }
        }

        composeRule.onNodeWithTag(ENTRY_SUGGESTIONS_SWITCH_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Scanlators").assertDoesNotExist()
    }

    @Test
    fun entryListSheet() {
        show(EntryListSettings(isLocalSort = true), suggestionsSwitch = EntrySuggestionsSwitch(isChecked = true) {})
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun entryListSheetDark() {
        show(EntryListSettings(), suggestionsSwitch = EntrySuggestionsSwitch(isChecked = false) {}, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h900dp-450dpi", fontScale = 1.3f)
    fun entryListSheetPtBrFontScale() {
        show(EntryListSettings(), suggestionsSwitch = EntrySuggestionsSwitch(isChecked = true) {})
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        settings: EntryListSettings,
        suggestionsSwitch: EntrySuggestionsSwitch? = null,
        darkTheme: Boolean = false,
    ): List<EntryListEvent> {
        val events = mutableListOf<EntryListEvent>()

        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface {
                    EntryListSheetContent(
                        settings = settings,
                        onEvent = { events += it },
                        onScanlators = {},
                        suggestionsSwitch = suggestionsSwitch,
                    )
                }
            }
        }

        // The sheet's animations must have ended, or a capture taken early is blank.
        composeRule.mainClock.advanceTimeBy(SETTLE_MILLIS)

        return events
    }

    private companion object {
        const val SETTLE_MILLIS = 1_000L
    }
}
