package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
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
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class EntryNoticeTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var opened = 0
    private var shown = 0

    private val notice =
        EntryNotice(
            text = "Migrada para MangaPlus\n40 lidos e 2 rastreadores vieram junto",
            actionLabel = "Ver tudo",
            onAction = { opened += 1 },
            onShow = { shown += 1 },
        )

    @Test
    fun entryMigrationNotice() {
        show()

        composeRule.onNodeWithText("Ver tudo").assertIsDisplayed()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun theButtonOpensWhatTheNoticeIsAbout() {
        show()
        composeRule.onNodeWithText("Ver tudo").performClick()
        composeRule.waitForIdle()

        assertEquals(1 to 1, opened to shown)
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                EntryContent(state = fullPage(), actions = EntryActions(), notice = notice)
            }
        }
    }
}
