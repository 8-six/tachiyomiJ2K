package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.domain.library.LibraryCategory
import eu.kanade.tachiyomi.domain.library.LibraryGroupKey
import eu.kanade.tachiyomi.domain.library.LibrarySort
import eu.kanade.tachiyomi.domain.library.LibrarySorting
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.TrackingStatus
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibrarySection
import eu.kanade.tachiyomi.feature.library.state.collapseEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class LibrarySectionHeaderTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val reading =
        LibrarySection(
            key = LibraryGroupKey.Category(LibraryCategory(id = 4L, name = "Reading")),
            title = "Reading",
            itemCount = 12,
        )

    @Test
    fun `a subcategory's header names its parent, as in J2K`() {
        val child = LibraryCategory(id = 5L, name = "Reading", parentName = "Shounen")

        show {
            LibrarySectionHeader(section = reading.copy(key = LibraryGroupKey.Category(child)))
        }

        composeRule.onNodeWithText("Shounen › Reading").assertExists()
    }

    @Test
    fun `tapping the header folds the section and reports its state`() {
        var toggles = 0

        show {
            LibrarySectionHeader(section = reading, isItemCountShown = true, onToggleCollapse = { toggles++ })
        }

        composeRule
            .onNode(isHeading())
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
            .performClick()

        assertEquals(1, toggles)
    }

    @Test
    fun `long pressing the header edits categories without folding the section`() {
        var toggles = 0
        var edits = 0

        show {
            LibrarySectionHeader(
                section = reading,
                onToggleCollapse = { toggles++ },
                onTitleLongClick = { edits++ },
            )
        }

        composeRule.onNode(isHeading()).performTouchInput { longClick() }

        assertEquals(0, toggles)
        assertEquals(1, edits)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun `default category and dynamic groups use translated names`() {
        show {
            Column {
                LibrarySectionHeader(section = LibrarySection(key = LibraryGroupKey.Category(null)))
                LibrarySectionHeader(
                    section = LibrarySection(key = LibraryGroupKey.Publication(PublicationStatus.ON_HIATUS)),
                )
                LibrarySectionHeader(section = LibrarySection(key = LibraryGroupKey.Tracking(null)))
            }
        }

        composeRule.onNodeWithText("Padrão").assertExists()
        composeRule.onNodeWithText("Em hiato").assertExists()
        composeRule.onNodeWithText("Não rastreado").assertExists()
    }

    @Test
    fun `the sort button names its sort and direction`() {
        var sortClicks = 0

        show {
            LibrarySectionHeader(
                section = reading.copy(sorting = LibrarySorting(sort = LibrarySort.LAST_READ, isAscending = false)),
                onToggleCollapse = {},
                onSortClick = { sortClicks++ },
            )
        }

        composeRule.onNodeWithContentDescription("Last read, Descending").performClick()

        assertEquals(1, sortClicks)
    }

    @Test
    fun `categories and dynamic groups fold with their own events`() {
        assertEquals(LibraryEvent.CategoryCollapsedToggled(4L), reading.collapseEvent())
        assertEquals(
            LibraryEvent.CategoryCollapsedToggled(0L),
            LibrarySection(key = LibraryGroupKey.Category(null)).collapseEvent(),
        )
        assertEquals(
            LibraryEvent.DynamicGroupCollapsedToggled("t|READING"),
            LibrarySection(key = LibraryGroupKey.Tracking(TrackingStatus.READING), collapseKey = "t|READING")
                .collapseEvent(),
        )
        assertNull(LibrarySection(key = LibraryGroupKey.All).collapseEvent())
    }

    @Test
    fun `language groups show the language name`() {
        assertEquals("English", languageName("en"))
        assertNull(languageName(" "))
    }

    @Test
    fun librarySectionHeaders() {
        show {
            Column {
                LibrarySectionHeader(
                    section = reading,
                    isItemCountShown = true,
                    onToggleCollapse = {},
                    onSortClick = {},
                )
                LibrarySectionHeader(
                    section =
                        reading
                            .copy(title = "Plan to read", isCollapsed = true, key = LibraryGroupKey.Category(null))
                            .copy(sorting = LibrarySorting(sort = LibrarySort.DATE_ADDED, isAscending = false)),
                    onToggleCollapse = {},
                    onSortClick = {},
                )
                LibrarySectionHeader(
                    section =
                        LibrarySection(
                            key = LibraryGroupKey.Author("A very long author name that has to give way"),
                            sorting = LibrarySorting(sort = LibrarySort.DRAG_AND_DROP),
                        ),
                    onToggleCollapse = {},
                    onSortClick = {},
                )
                LibrarySectionHeader(section = LibrarySection(key = LibraryGroupKey.All))
            }
        }

        composeRule.onRoot().captureRoboImage()
    }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.background) {
                    content()
                }
            }
        }
    }
}
