package eu.kanade.tachiyomi.feature.library.categories

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.CategoryDetails
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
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
class CategoriesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<CategoriesEvent>()
    private val nameField = hasSetTextAction() and hasAnyAncestor(isDialog())

    private val loaded =
        CategoriesUiState(
            categories =
                CategoryRows(
                    listOf(
                        CategoryRow(id = 1L, name = "Reading"),
                        CategoryRow(id = 2L, name = "Later"),
                        CategoryRow(id = 3L, name = "Done"),
                    ),
                ),
            isLoading = false,
        )

    @Test
    fun `create opens an empty name dialog that refuses a taken name`() {
        show(loaded)

        composeRule.onNodeWithText("Create new category").performClick()
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).assertIsNotEnabled()
        composeRule.onNode(nameField).performTextReplacement("later")
        composeRule.onNodeWithText("A category with that name already exists").assertExists()
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).assertIsNotEnabled()
        composeRule.onNode(nameField).performTextReplacement("Someday")
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).assertIsEnabled().performClick()

        assertEquals(
            listOf(CategoriesEvent.Created("Someday", CategoryFlags(download = CategoryFlag.DEFAULT))),
            events,
        )
    }

    @Test
    fun `edit renames the row it belongs to`() {
        show(loaded)

        composeRule.onAllNodesWithContentDescription("Manage category")[1].performClick()
        composeRule.onNode(nameField).assertTextContains("Later").performTextReplacement("Someday")
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(
            listOf(CategoriesEvent.Edited(id = 2L, name = "Someday", flags = CategoryFlags(CategoryFlag.DEFAULT))),
            events,
        )
    }

    @Test
    fun `delete asks before it removes the category`() {
        show(loaded)

        composeRule.onAllNodesWithContentDescription("Delete")[0].performClick()
        composeRule.onNodeWithText("Delete category?").assertExists()
        composeRule.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(listOf(CategoriesEvent.Deleted(1L)), events)
    }

    @Test
    fun `move down from accessibility actions reorders the rows`() {
        show(loaded)

        composeRule.onNodeWithText("Reading").assertExists()
        composeRule
            .onAllNodesWithContentDescription("Drag to reorder")[0]
            .assertExists()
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
    fun `a category asked for opens its dialog and leaves when it closes`() {
        var left = 0

        show(loaded, onBack = { left++ }, editId = 2L)
        composeRule.onNode(nameField).assertTextContains("Later").performTextReplacement("Someday")
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(1, left)
        assertEquals(2L, (events.single() as CategoriesEvent.Edited).id)
    }

    @Test
    fun `a category asked for has no dialog until its row has loaded`() {
        show(CategoriesUiState(), editId = 2L)

        composeRule.onNode(isDialog()).assertDoesNotExist()
    }

    @Test
    fun `the novel library's categories are named apart, as in J2K`() {
        show(loaded.copy(kind = MediaKind.NOVEL))

        composeRule.onNodeWithText("Edit novel categories").assertExists()
    }

    @Test
    fun `back leaves the screen`() {
        var backs = 0

        show(loaded, onBack = { backs++ })
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun categoriesScreen() {
        show(loaded)

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun categoriesScreenTree() {
        val tree =
            CategoryRows(
                listOf(
                    CategoryRow(id = 1L, name = "Shounen"),
                    CategoryRow(id = 2L, name = "Reading", details = CategoryDetails(parentName = "Shounen")),
                    CategoryRow(id = 3L, name = "Weekly", details = CategoryDetails(parentName = "Reading")),
                    CategoryRow(id = 4L, name = "Done"),
                ),
            )

        show(loaded.copy(categories = tree.withDepths()))

        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `depth counts the parents listed, stops at four and at a cycle`() {
        val chain =
            (1..6).map { level ->
                CategoryRow(
                    id = level.toLong(),
                    name = "$level",
                    details = CategoryDetails(parentName = "${level - 1}".takeIf { level > 1 }),
                )
            }

        val cycle =
            listOf(
                CategoryRow(id = 7L, name = "a", details = CategoryDetails(parentName = "b")),
                CategoryRow(id = 8L, name = "b", details = CategoryDetails(parentName = "a")),
                CategoryRow(id = 9L, name = "c", details = CategoryDetails(parentName = "gone")),
            )

        val depths = CategoryRows(chain + cycle).withDepths().items.map { row -> row.name to row.depth }

        assertEquals(
            listOf("1" to 0, "2" to 1, "3" to 2, "4" to 3, "5" to 4, "6" to 4, "c" to 0, "a" to 0, "b" to 1),
            depths,
        )
    }

    @Test
    fun `manage category cycles a box and saves it with the name unchanged`() {
        show(loaded.copy(rules = CategoryRules(updateInterval = 12, updateExcluded = setOf(9L))))

        composeRule.onAllNodesWithContentDescription("Manage category")[0].performClick()
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).assertIsNotEnabled()
        composeRule.onNodeWithText("Include in global update").performClick()
        composeRule.onNodeWithText("Include in global update").performClick()
        composeRule.onNode(hasStateDescription("Excluded")).assertExists()
        composeRule.onNode(hasText("Save") and hasAnyAncestor(isDialog())).performClick()

        assertEquals(
            listOf(
                CategoriesEvent.Edited(
                    id = 1L,
                    name = "Reading",
                    flags = CategoryFlags(download = CategoryFlag.DEFAULT, update = CategoryFlag.EXCLUDED),
                ),
            ),
            events,
        )
    }

    @Test
    fun manageCategoryDialog() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CategoryEditDialog(
                    editing = CategoryRow(id = 1L, name = "Reading"),
                    categories = loaded.categories,
                    flags = CategoryFlags(download = CategoryFlag.INCLUDED, update = CategoryFlag.EXCLUDED),
                    onConfirm = { _, _, _ -> },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    // The dialogs are shown on their own: a press behind the scrim leaves a ripple that differs run to run.
    @Test
    fun categoryNameDialogTaken() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CategoryEditDialog(
                    editing = null,
                    categories = loaded.categories,
                    flags = CategoryFlags(download = CategoryFlag.DEFAULT),
                    onConfirm = { _, _, _ -> },
                    onDismiss = {},
                )
            }
        }

        composeRule.onNode(nameField).performTextReplacement("later")

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun categoryDeleteDialogDark() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CategoryDeleteDialog(onConfirm = {}, onDismiss = {})
            }
        }

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun categoriesScreenEmptyDark() {
        show(CategoriesUiState(isLoading = false))

        composeRule.onNodeWithText("Create new category").assertExists()
        composeRule.onRoot().captureRoboImage()
    }

    private fun hasCustomAction(label: String): SemanticsMatcher =
        SemanticsMatcher("has the $label action") { node ->
            node.config
                .getOrNull(SemanticsActions.CustomActions)
                .orEmpty()
                .any { action -> action.label == label }
        }

    private fun show(
        state: CategoriesUiState,
        onBack: () -> Unit = {},
        editId: Long? = null,
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                CategoriesContent(
                    state = state,
                    onEvent = { event -> events += event },
                    onBack = onBack,
                    editId = editId,
                )
            }
        }
    }
}
