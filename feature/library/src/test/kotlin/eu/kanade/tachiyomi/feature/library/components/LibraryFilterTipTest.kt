package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h720dp-450dpi", fontScale = 0.85f)
class LibraryFilterTipTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the cross dismisses the filter tip`() {
        var isDismissed = false

        show(onDismiss = { isDismissed = true })

        composeRule.onNodeWithText("Tap the Library icon to show filters").assertExists()
        composeRule.onNodeWithContentDescription("Dismiss").performClick()

        assertTrue(isDismissed)
    }

    @Test
    fun `the tip names the tab it is shown in`() {
        show(kind = MediaKind.NOVEL)

        composeRule.onNodeWithText("Tap the Novels icon to show filters").assertExists()
    }

    @Test
    fun libraryFilterTip() {
        show()

        composeRule.onNodeWithTag(LIBRARY_FILTER_TIP_TAG).captureRoboImage()
    }

    private fun show(
        kind: MediaKind = MediaKind.MANGA,
        onDismiss: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    LibraryFilterTip(kind = kind, onDismiss = onDismiss, modifier = Modifier.padding(16.dp))
                }
            }
        }
    }
}
