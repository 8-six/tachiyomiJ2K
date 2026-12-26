package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertTouchWidthIsEqualTo
import androidx.compose.ui.test.assertWidthIsAtLeast
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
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
    fun `an icon button goes where its parent's modifier puts it`() {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                Box(modifier = Modifier.size(200.dp).testTag("parent")) {
                    listOf("Named" to Alignment.TopEnd, null to Alignment.BottomEnd).forEach { (name, corner) ->
                        TachiIconButton(
                            icon = Icons.Default.Refresh,
                            contentDescription = name,
                            onClick = {},
                            modifier = Modifier.align(corner).testTag(corner.toString()),
                        )
                    }
                }
            }
        }

        val parent = composeRule.onNodeWithTag("parent").getBoundsInRoot()

        listOf(Alignment.TopEnd, Alignment.BottomEnd).forEach { corner ->
            assertEquals(parent.right, composeRule.onNodeWithTag(corner.toString()).getBoundsInRoot().right)
        }

        assertEquals(parent.right, composeRule.onNodeWithContentDescription("Named").getBoundsInRoot().right)
    }

    @Test
    fun `a tonal icon button follows the spacing control and keeps the touch target`() {
        var control = 0.dp

        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                control = LocalTachiSpacing.current.control
                TachiTonalIconButton(onClick = {}, modifier = Modifier.testTag("tonal")) {
                    Icon(imageVector = Icons.Default.Refresh, contentDescription = "Refresh")
                }
            }
        }

        val bounds = composeRule.onNodeWithTag("tonal").getBoundsInRoot()

        assertEquals(control.value, (bounds.right - bounds.left).value, 0.5f)
        assertEquals(control.value, (bounds.bottom - bounds.top).value, 0.5f)
        composeRule
            .onNodeWithTag("tonal")
            .assertTouchHeightIsEqualTo(48.dp)
            .assertTouchWidthIsEqualTo(48.dp)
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
