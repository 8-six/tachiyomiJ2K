package eu.kanade.tachiyomi.feature.library.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

private const val TILE = "tile"

/** A page fades each draw on its own, so the title must not stay drawn under a cover. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LibraryCoverTitleTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var title by mutableStateOf("WWWW WWWW")

    @OptIn(ExperimentalCoilApi::class)
    @Test
    fun `once the cover is there the title behind it is not drawn`() {
        // A see-through picture: whatever is still drawn under it can be seen.
        val clear = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { clear },
            ) {
                TachiTheme(dynamicColor = false) {
                    LibraryCover(
                        entry = previewEntry(title = title).copy(coverUrl = "cover://clear"),
                        shape = RectangleShape,
                        isBadgeShown = false,
                        modifier = Modifier.size(width = 100.dp, height = 150.dp).testTag(TILE),
                    )
                }
            }
        }

        val titled = picture()

        title = ""
        composeRule.waitForIdle()

        assertTrue(titled.sameAs(picture()))
    }

    private fun picture(): Bitmap {
        val image =
            composeRule
                .onNodeWithTag(TILE)
                .captureToImage()

        return image.asAndroidBitmap()
    }
}
