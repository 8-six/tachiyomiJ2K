package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.manga.state.EntryCategoryPick
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h720dp-xhdpi")
class EntryCategorySheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val created = mutableListOf<String>()
    private var picked: Set<String> = emptySet()

    @Test
    fun `a new category is saved, ticked and picked, as in J2K`() {
        show()

        composeRule.onNodeWithText("New").performClick()
        composeRule.onNode(hasSetTextAction()).performTextInput("Later")
        composeRule.onNodeWithText("Create").performClick()

        composeRule.onNodeWithText("Later").assertIsOn()
        composeRule.onNodeWithText("Save").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("Later"), created)
        assertEquals(setOf("Reading", "Later"), picked)
    }

    @Test
    fun entryCategorySheet() {
        show()

        composeRule.onAllNodes(isDialog()).onFirst().captureRoboImage()
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryCategorySheet(
                    pick = EntryCategoryPick(names = listOf("Reading", "Done"), selected = setOf("Reading")),
                    onPick = { names -> picked = names },
                    onDismiss = {},
                    onCreate = { name -> created += name },
                )
            }
        }
    }
}
