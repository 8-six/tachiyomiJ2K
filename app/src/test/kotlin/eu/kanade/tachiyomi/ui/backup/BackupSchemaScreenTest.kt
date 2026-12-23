package eu.kanade.tachiyomi.ui.backup

import android.content.ClipboardManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.backup.Backup
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp-xhdpi", fontScale = 0.85f)
class BackupSchemaScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var backs = 0

    @Test
    fun `copies the whole schema and goes back`() {
        show()
        composeRule.onNodeWithText("Backup file schema").assertIsDisplayed()
        composeRule.onNodeWithTag(BACKUP_SCHEMA_COPY_TAG).performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithContentDescription("Back").performClick()

        val clipboard = RuntimeEnvironment.getApplication().getSystemService(ClipboardManager::class.java)

        assertEquals(Backup.schema, clipboard.primaryClip?.getItemAt(0)?.text)
        assertEquals(1, backs)
    }

    @Test
    fun light() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun dark() {
        show(darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(fontScale = 1.3f)
    fun fontScale() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi", fontScale = 0.85f)
    fun ptBr() {
        show()
        composeRule.onRoot().captureRoboImage()
    }

    private fun show(darkTheme: Boolean = false) {
        composeRule.setContent {
            TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                BackupSchemaScreen(schema = Backup.schema, onBack = { backs++ })
            }
        }
    }
}
