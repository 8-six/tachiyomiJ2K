package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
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
@Config(qualifiers = "w360dp-h900dp-xhdpi")
class EntryListSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun sortControlsSendTheChosenOrder() {
        val events = show(EntryListSettings())

        composeRule.onNodeWithText("By upload date").performClick()
        composeRule.onNodeWithText("Descending").performClick()

        assertEquals(
            listOf(
                EntryListEvent.SortChanged(sort = ChapterSortOrder.UPLOAD_DATE, isDescending = true),
                EntryListEvent.SortChanged(sort = ChapterSortOrder.SOURCE, isDescending = false),
            ),
            events,
        )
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
    fun entryListSheet() {
        show(EntryListSettings(isLocalSort = true))
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(settings: EntryListSettings): List<EntryListEvent> {
        val events = mutableListOf<EntryListEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryListSheetContent(
                    settings = settings,
                    hasScanlators = true,
                    onEvent = { events += it },
                    onScanlators = {},
                )
            }
        }

        return events
    }
}
