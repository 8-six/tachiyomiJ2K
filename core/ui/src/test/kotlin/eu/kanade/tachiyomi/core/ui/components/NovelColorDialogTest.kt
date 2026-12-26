package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPapers
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-mdpi", fontScale = 0.85f)
class NovelColorDialogTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val picks = mutableListOf<Color?>()

    @Test
    fun `a swatch fills the hex field and ok returns it`() {
        show(color = NovelPapers.CustomTexts.first())
        composeRule.onNodeWithContentDescription("#1F1F1F").assertIsSelected()
        composeRule.onNodeWithContentDescription("#5B4636").performClick()
        composeRule.onNodeWithText("#5B4636").assertExists()
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).assertTouchHeightIsEqualTo(48.dp).performClick()

        assertEquals(listOf<Color?>(Color(0xFF5B4636)), picks)
    }

    @Test
    fun `a typed hex code is picked and a broken one cannot be`() {
        show(color = Color.Black)
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("#12")
        composeRule.onNodeWithText("Use the format #RRGGBB").assertExists()
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).assertIsNotEnabled()
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("123456")
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).assertIsEnabled().performClick()

        assertEquals(listOf<Color?>(Color(0xFF123456)), picks)
    }

    @Test
    fun `a hard to read color warns and can still be picked`() {
        show(color = Color.Black)
        composeRule.onNodeWithTag(NOVEL_LOW_CONTRAST_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("#F0F0F0")
        composeRule.onNodeWithTag(NOVEL_LOW_CONTRAST_TAG).assertExists()
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).performClick()

        assertEquals(listOf<Color?>(Color(0xFFF0F0F0)), picks)
    }

    @Test
    fun `automatic returns no color`() {
        show(color = Color.Black)
        composeRule.onNodeWithText("Automatic").performClick()
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).performClick()

        assertEquals(listOf<Color?>(null), picks)
    }

    @Test
    fun `without automatic an empty field picks nothing`() {
        show(color = Color.Black, isAutomaticOffered = false)
        composeRule.onNodeWithText("Automatic").assertDoesNotExist()
        composeRule.onNodeWithTag(NOVEL_COLOR_FIELD_TAG).performTextReplacement("")
        composeRule.onNodeWithTag(NOVEL_COLOR_CONFIRM_TAG).assertIsNotEnabled()
    }

    @Test
    fun colorDialogLight() = capture(isDark = false, color = Color(0xFF5B4636))

    @Test
    fun colorDialogDark() = capture(isDark = true, color = Color(0xFFDADADA))

    @Test
    @Config(qualifiers = "w452dp-h985dp-mdpi", fontScale = 1.3f)
    fun colorDialogFontScale() = capture(isDark = false, color = null)

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-mdpi", fontScale = 0.85f)
    fun colorDialogPortuguese() = capture(isDark = false, color = Color(0xFFF2E6C9))

    private fun capture(
        isDark: Boolean,
        color: Color?,
    ) {
        show(color = color, isDark = isDark)
        composeRule.onNode(isDialog()).captureRoboImage()
    }

    private fun show(
        color: Color?,
        isAutomaticOffered: Boolean = true,
        isDark: Boolean = false,
    ) {
        composeRule.setContent {
            TachiTheme(darkTheme = isDark, dynamicColor = false) {
                NovelColorDialog(
                    title = "Text color",
                    color = color,
                    swatches = NovelPapers.CustomTexts,
                    paper = { picked ->
                        NovelPaper(
                            background = NovelPapers.Light.background,
                            text = picked ?: NovelPapers.Light.text,
                        )
                    },
                    onPick = { picked -> picks += picked },
                    onDismiss = {},
                    isAutomaticOffered = isAutomaticOffered,
                )
            }
        }
    }
}
