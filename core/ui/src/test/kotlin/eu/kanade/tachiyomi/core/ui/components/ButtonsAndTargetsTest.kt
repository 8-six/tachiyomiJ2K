package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ButtonsAndTargetsTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `tachi button meets 48 dp and reports clicks`() {
        var isClicked = false

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiButton(text = "Open", onClick = { isClicked = true })
            }
        }

        composeRule
            .onNodeWithText("Open")
            .assertHasClickAction()
            .assertTouchHeightIsEqualTo(48.dp)
            .assertWidthIsAtLeast(48.dp)
            .performClick()
        assertTrue(isClicked)
    }

    @Test
    fun `icon button has a required description and 48 dp bounds`() {
        var isClicked = false

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiIconButton(
                    icon = Icons.Default.Refresh,
                    contentDescription = "Refresh library",
                    onClick = { isClicked = true },
                )
            }
        }

        composeRule
            .onNodeWithContentDescription("Refresh library")
            .assertHasClickAction()
            .assertTouchHeightIsEqualTo(48.dp)
            .assertTouchWidthIsEqualTo(48.dp)
            .performClick()
        assertTrue(isClicked)
    }

    @Test
    fun `disabled button does not report clicks`() {
        var isClicked = false

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                TachiButton(text = "Disabled", onClick = { isClicked = true }, enabled = false)
            }
        }

        composeRule.onNodeWithText("Disabled").performClick()
        assertTrue(!isClicked)
    }
}
