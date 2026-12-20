package eu.kanade.tachiyomi.core.ui.cover

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class CoverImageTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a bitmap cover shows with the given content description`() {
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF1565C0.toInt()) }

        show {
            CoverImage(
                model = bitmap,
                contentDescription = "Blue Period cover",
                modifier = Modifier.size(120.dp),
            )
        }

        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(COVER_SUCCESS_TAG).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(COVER_SUCCESS_TAG).assertExists()
        composeRule.onNodeWithContentDescription("Blue Period cover").assertExists()
    }

    @Test
    fun `a broken image shows the themed error placeholder`() {
        show {
            CoverImage(
                model = "not an image".encodeToByteArray(),
                contentDescription = "Broken cover",
                modifier = Modifier.size(120.dp),
            )
        }

        composeRule.waitUntil(timeoutMillis = WAIT_MILLIS) {
            composeRule.onAllNodesWithTag(COVER_ERROR_TAG).fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag(COVER_ERROR_TAG).assertExists()
        composeRule.onNodeWithContentDescription("Broken cover").assertExists()
    }

    @Test
    fun `a decorative cover has no content description`() {
        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFF1565C0.toInt()) }

        show {
            CoverImage(
                model = bitmap,
                contentDescription = null,
                modifier = Modifier.size(120.dp),
                crossfadeMillis = 0,
            )
        }

        composeRule
            .onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription))
            .assertCountEquals(0)
    }

    private fun show(content: @Composable () -> Unit) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                content()
            }
        }
    }

    private companion object {
        const val WAIT_MILLIS = 5_000L
    }
}
