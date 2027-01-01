package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isSelectable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryLayout
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState
import eu.kanade.tachiyomi.feature.library.state.categorySectionId
import eu.kanade.tachiyomi.feature.library.state.layoutFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class CategoriesPageTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<CategoriesEvent>()
    private val libraryEvents = mutableListOf<LibraryEvent>()
    private val libraryActions = mutableListOf<LibraryEvent>()
    private val hasClick = SemanticsMatcher.keyIsDefined(SemanticsActions.OnClick)
    private val inMenu = hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.IsPopup))
    private val nameField = hasSetTextAction() and hasAnyAncestor(isDialog())

    private val loaded =
        CategoriesUiState(
            categories =
                CategoryRows(
                    listOf(
                        CategoryRow(id = 1L, name = "Reading", ids = setOf(1L, 11L), mangaCount = 58, novelCount = 4),
                        CategoryRow(id = 2L, name = "Later", mangaCount = 1),
                        CategoryRow(id = 3L, name = "Done"),
                    ),
                ),
            isLoading = false,
        )

    @Test
    fun `new asks for a name and refuses a taken one`() {
        show(loaded)

        composeRule.onNodeWithText("New").performClick()
        composeRule.onNode(hasText("Create") and hasAnyAncestor(isDialog())).assertIsNotEnabled()
        composeRule.onNode(nameField).performTextReplacement("later")
        composeRule.onNode(hasText("Create") and hasAnyAncestor(isDialog())).assertIsNotEnabled()
        composeRule.onNode(nameField).performTextReplacement("Someday")
        composeRule.onNode(hasText("Create") and hasAnyAncestor(isDialog())).assertIsEnabled().performClick()

        assertEquals(listOf(CategoriesEvent.Created("Someday")), events)
    }

    @Test
    fun `rename keeps what else is chosen for the category`() {
        val details = CategoryDetails(updateInterval = 24)
        val rows = CategoryRows(listOf(CategoryRow(id = 2L, name = "Later", details = details)))

        show(loaded.copy(categories = rows))
        pick(category = "Later", "Rename")
        composeRule.onNode(nameField).assertTextContains("Later").performTextReplacement("Someday")
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf(CategoriesEvent.Edited(id = 2L, name = "Someday", details = details)), events)
    }

    @Test
    fun `delete names the category before it goes`() {
        show(loaded)

        pick(category = "Reading", "Delete")
        composeRule.onNode(hasText("Reading", substring = true) and hasAnyAncestor(isDialog())).assertExists()
        composeRule.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf(CategoriesEvent.Deleted(setOf(1L))), events)
    }

    @Test
    fun `a press on a category opens its menu, whose pages change one thing each`() {
        show(loaded)

        composeRule.onNodeWithText("Reading").performClick()
        composeRule.onNodeWithText("Format").performClick()
        composeRule.onNodeWithText("List").performClick()
        pick(category = "Reading", "Schedule", "Daily")
        pick(category = "Reading", "Status", "Completed")
        pick(category = "Reading", "Parent category", "Done")
        pick(category = "Reading", "Downloads", "Excluded")
        pick(category = "Reading", "Hide")

        val display = (libraryEvents.single() as LibraryEvent.DisplaySettingsChanged).settings

        assertEquals(LibraryLayout.LIST, display.layoutFor(categorySectionId(1L)))
        assertEquals(
            listOf(
                CategoriesEvent.Edited(id = 1L, name = "Reading", details = CategoryDetails(updateInterval = 24)),
                CategoriesEvent.Edited(id = 1L, name = "Reading", details = CategoryDetails(trackerStatus = 2)),
                CategoriesEvent.Edited(id = 1L, name = "Reading", details = CategoryDetails(parentName = "Done")),
                CategoriesEvent.Edited(
                    id = 1L,
                    name = "Reading",
                    flags = CategoryFlags(download = CategoryFlag.EXCLUDED),
                ),
                CategoriesEvent.HiddenChanged(ids = setOf(1L), isHidden = true),
            ),
            events,
        )
    }

    @Test
    fun `a hidden category says so and can be shown again`() {
        show(loaded.copy(hiddenIds = setOf(2L)))

        composeRule.onNodeWithText("Hidden").assertExists()
        pick(category = "Later", "Show")

        assertEquals(listOf(CategoriesEvent.HiddenChanged(ids = setOf(2L), isHidden = false)), events)
    }

    @Test
    fun `the rows under the list choose where the library opens and where new works go`() {
        show(loaded.copy(hiddenIds = setOf(3L)))

        composeRule.onNodeWithText("Last viewed").performScrollTo().performClick()
        composeRule.onNode(hasText("Later") and isSelectable()).performScrollTo().performClick()
        composeRule.onNodeWithText("New works in").performScrollTo().performClick()
        composeRule.onNode(hasText("Default") and isSelectable()).performScrollTo().performClick()

        assertEquals(listOf(CategoriesEvent.OpeningPicked(2), CategoriesEvent.NewWorksPicked(0)), events)
    }

    @Test
    fun `a long press selects several, which update, are read, hide and go together`() {
        show(loaded)

        select(first = "Reading", second = "Later")
        composeRule.onNodeWithText("2 selected").assertExists()
        composeRule.onNodeWithContentDescription("Update").performClick()
        composeRule.onNodeWithContentDescription("Mark as read").performClick()

        assertEquals(
            listOf(
                LibraryEvent.CategoriesUpdateRequested(setOf(1L, 11L, 2L)),
                LibraryEvent.CategoriesMarkedRead(setOf(1L, 11L, 2L)),
            ),
            libraryActions,
        )

        composeRule.onNodeWithContentDescription("Hide").performClick()
        composeRule.onNodeWithText("Your categories").assertExists()

        select(first = "Later", second = "Done")
        composeRule.onNodeWithContentDescription("Delete").performClick()
        composeRule.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(
            listOf(
                CategoriesEvent.HiddenChanged(ids = setOf(1L, 2L), isHidden = true),
                CategoriesEvent.Deleted(setOf(2L, 3L)),
            ),
            events,
        )
    }

    @Test
    fun `move down from accessibility actions reorders the rows`() {
        show(loaded)

        val row =
            composeRule
                .onNode(hasCustomAction("Move down") and hasAnyDescendant(hasText("Reading")))
                .fetchSemanticsNode()

        composeRule.runOnIdle {
            row.config[SemanticsActions.CustomActions]
                .first { action -> action.label == "Move down" }
                .action()
        }

        assertEquals(listOf(CategoriesEvent.Reordered(listOf(2L, 1L, 3L))), events)
    }

    @Test
    fun `a long list shows five until the rest is asked for`() {
        val rows = (1..8).map { number -> CategoryRow(id = number.toLong(), name = "Shelf $number") }

        show(loaded.copy(categories = CategoryRows(rows)))
        composeRule.onNodeWithText("Shelf 5").assertExists()
        composeRule.onNodeWithText("Shelf 6").assertDoesNotExist()
        composeRule.onNodeWithText("Show more").performClick()

        composeRule.onNodeWithText("Shelf 6").assertExists()
        composeRule.onNodeWithText("Show more").assertDoesNotExist()
    }

    @Test
    @Config(qualifiers = "w452dp-h400dp-450dpi")
    fun `categories that load after the page opens show from the first`() {
        var state by mutableStateOf(CategoriesUiState())
        val rows = (1..6).map { number -> CategoryRow(id = number.toLong(), name = "Shelf $number") }

        show { CategoriesEditor(state = state, onEvent = {}) }
        composeRule.waitForIdle()
        state = loaded.copy(categories = CategoryRows(rows))

        composeRule.onNodeWithText("Shelf 1").assertIsDisplayed()
    }

    @Test
    fun `undo in the notice brings the deleted categories back`() {
        show(loaded.copy(notice = CategoriesNotice.Deleted(id = 7L, count = 2)))

        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf(CategoriesEvent.DeleteUndone(7L)), events)
    }

    private fun pick(
        category: String,
        vararg items: String,
    ) {
        composeRule.onNodeWithContentDescription("Options of $category").performClick()
        items.forEach { item -> composeRule.onNode(hasText(item) and hasClick and inMenu).performClick() }
    }

    private fun select(
        first: String,
        second: String,
    ) {
        composeRule.onNodeWithText(first).performTouchInput { longClick() }
        composeRule.onNodeWithText(second).performClick()
    }

    private fun hasCustomAction(label: String): SemanticsMatcher =
        SemanticsMatcher("has the $label action") { node ->
            node.config
                .getOrNull(SemanticsActions.CustomActions)
                .orEmpty()
                .any { action -> action.label == label }
        }

    private fun show(state: CategoriesUiState) =
        show { CategoriesEditor(state = state, onEvent = { event -> events += event }) }

    private fun show(editor: () -> CategoriesEditor) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface {
                    CategoriesPage(
                        library = LibraryUiState(isLoading = false),
                        editor = editor(),
                        onLibraryEvent = { event -> libraryEvents += event },
                        onLibraryAction = { event -> libraryActions += event },
                        settings = {},
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}
