package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchBuilderState
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchInsert
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import java.time.ZoneOffset

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibrarySearchBuilderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val inserts = mutableListOf<LibrarySearchInsert>()
    private val full =
        LibrarySearchBuilderState(
            seriesTypes = listOf(SeriesType.MANGA, SeriesType.MANHWA),
            hasScore = true,
            hasQuery = true,
        )

    @Test
    fun `a field is inserted as included, excluded or optional`() {
        show(full)
        composeRule.onNodeWithText("Author").performClick()
        composeRule.onNodeWithText("Exclude").performClick()
        composeRule.onNodeWithText("Optional").performClick()
        composeRule.onNodeWithText("Show entries that optionally…").assertIsDisplayed()
        composeRule.onNodeWithText("Author").performClick()

        val author = LibrarySearchInsert(term = "author:\"\"", isValuePending = true)

        assertEquals(listOf(author, author.copy(isExcluded = true, isOptional = true)), inserts)
    }

    @Test
    fun `optional needs something to be optional to`() {
        show(full.copy(hasQuery = false))

        composeRule.onNodeWithText("Optional").assertDoesNotExist()
    }

    @Test
    fun `menus insert the comparison and the value`() {
        show(full)
        composeRule.onNodeWithText("Score").performClick()
        composeRule.onNodeWithText("More than").performClick()
        composeRule.onNodeWithText("Series type").performClick()
        composeRule.onNodeWithText("Manhwa").performClick()
        composeRule.onNodeWithText("Bookmark color").performClick()
        composeRule.onNodeWithText("Red").performClick()

        assertEquals(listOf("score>", "st:manhwa", "bmcolor:red"), inserts.map { insert -> insert.term })
    }

    @Test
    fun `a date waits for a day before it applies`() {
        show(full)
        composeRule.onNodeWithText("Date added").performClick()
        composeRule.onNodeWithText("After").performClick()

        composeRule.onNodeWithText("Apply").assertIsNotEnabled()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("Apply").assertDoesNotExist()
        assertTrue(inserts.isEmpty())
    }

    @Test
    fun `a range opens the range picker`() {
        show(full)
        composeRule.onNodeWithText("Date added").performClick()
        composeRule.onNodeWithText("Between").performClick()

        composeRule.onNodeWithText("Apply").assertIsNotEnabled()
        composeRule.onNodeWithText("Start date", substring = true, useUnmergedTree = true).assertExists()
    }

    @Test
    fun `days run from the first work added to today`() {
        val days = LibrarySearchDays(first = LocalDate.of(2024, 3, 10), today = LocalDate.of(2026, 1, 5))

        assertEquals(2024..2026, days.years)
        assertFalse(days.isSelectableDate(millis(LocalDate.of(2024, 3, 9))))
        assertTrue(days.isSelectableDate(millis(LocalDate.of(2024, 3, 10))))
        assertTrue(days.isSelectableDate(millis(LocalDate.of(2026, 1, 5))))
        assertFalse(days.isSelectableDate(millis(LocalDate.of(2026, 1, 6))))
    }

    @Test
    fun builderLight() {
        show(full)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun builderDark() {
        show(full, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun builderLargeFont() {
        show(full)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun builderPortuguese() {
        show(full)
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(
        state: LibrarySearchBuilderState,
        darkTheme: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                Surface { LibrarySearchBuilderContent(state = state, onInsert = inserts::add) }
            }
        }
    }

    private fun millis(day: LocalDate): Long =
        day
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
}
