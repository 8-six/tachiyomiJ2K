package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.library.state.LibraryFilterItem
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val DRAG_STEPS = 8
private const val LONG_PRESS_MILLIS = 1_000L

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h720dp-450dpi", fontScale = 0.85f)
class LibraryFilterOrderDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `dragging a handle past the next row swaps them`() {
        val saved = drag { composeRule.onAllNodesWithContentDescription("Drag to reorder", useUnmergedTree = true)[0] }

        assertEquals(listOf(LibraryFilterItem.UNREAD, LibraryFilterItem.UNREAD_PROGRESS), saved.take(2))
    }

    @Test
    fun `a long press on a row drags it too`() {
        val saved = drag(isLongPressed = true) { composeRule.onNodeWithText("Read progress") }

        assertEquals(listOf(LibraryFilterItem.UNREAD, LibraryFilterItem.UNREAD_PROGRESS), saved.take(2))
    }

    @Test
    fun `screen readers move a group, but not past the ends`() {
        var saved: List<LibraryFilterItem>? = null

        show(onConfirm = { saved = it })

        fun actions(label: String) =
            composeRule.onNodeWithText(label).fetchSemanticsNode().config[SemanticsActions.CustomActions]

        assertEquals(listOf("Move down"), actions("Read progress").map { action -> action.label })
        composeRule.runOnIdle { actions("Read progress").single().action() }
        composeRule.onNodeWithText("Reorder").performClick()

        assertEquals(listOf(LibraryFilterItem.UNREAD, LibraryFilterItem.UNREAD_PROGRESS), saved?.take(2))
    }

    private fun top(label: String): Float {
        val node = composeRule.onNodeWithText(label).fetchSemanticsNode()

        return node.positionInRoot.y
    }

    // Drags [node] down by one row's height and confirms.
    private fun drag(
        isLongPressed: Boolean = false,
        node: () -> SemanticsNodeInteraction,
    ): List<LibraryFilterItem> {
        var saved: List<LibraryFilterItem> = emptyList()

        show(onConfirm = { saved = it })
        val rowHeight = top("Unread") - top("Read progress")

        node().performTouchInput {
            down(center)

            if (isLongPressed) advanceEventTime(LONG_PRESS_MILLIS)

            repeat(DRAG_STEPS) { moveBy(Offset(x = 0f, y = rowHeight / DRAG_STEPS)) }
            up()
        }

        composeRule.onNodeWithText("Reorder").performClick()

        return saved
    }

    @Test
    fun libraryFilterOrderDialog() {
        show()

        composeRule.onNode(isDialog()).captureRoboImage()
    }

    private fun show(onConfirm: (List<LibraryFilterItem>) -> Unit = {}) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    LibraryFilterOrderDialog(
                        order = LibraryFilterItem.DEFAULT_ORDER,
                        onConfirm = onConfirm,
                        onDismiss = {},
                    )
                }
            }
        }
    }
}
