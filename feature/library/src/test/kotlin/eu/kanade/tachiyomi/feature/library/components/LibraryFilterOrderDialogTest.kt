package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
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

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h720dp-450dpi", fontScale = 0.85f)
class LibraryFilterOrderDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `moving a group down and confirming sends the new order`() {
        var saved: List<LibraryFilterItem>? = null

        show(onConfirm = { saved = it })

        composeRule.onAllNodesWithContentDescription("Move down")[0].performClick()
        composeRule.onNodeWithText("Reorder").performClick()

        assertEquals(
            listOf(
                LibraryFilterItem.UNREAD,
                LibraryFilterItem.UNREAD_PROGRESS,
                LibraryFilterItem.DOWNLOADED,
                LibraryFilterItem.COMPLETED,
                LibraryFilterItem.SERIES_TYPE,
                LibraryFilterItem.BOOKMARKED,
                LibraryFilterItem.TRACKED,
            ),
            saved,
        )
    }

    @Test
    fun `the last group cannot move down`() {
        show()

        composeRule.onNodeWithText("Read progress").assertExists()
        composeRule.onAllNodesWithContentDescription("Move down").onLast().assertIsNotEnabled()
        composeRule.onAllNodesWithContentDescription("Move up")[0].assertIsNotEnabled()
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
