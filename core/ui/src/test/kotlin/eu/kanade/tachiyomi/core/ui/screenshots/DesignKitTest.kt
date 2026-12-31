package eu.kanade.tachiyomi.core.ui.screenshots

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.v2.runComposeUiTest
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.ui.cover.COVER_SUCCESS_TAG
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The whole design system on one image, light and dark. `tools/screenshots/design_kit.sh` makes just these two. */
@OptIn(ExperimentalTestApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class DesignKitTest {
    @Test
    fun kitLight() = capture(isDark = false)

    @Test
    fun kitDark() = capture(isDark = true)

    @Test
    fun `every component is on the kit`() {
        val kit =
            File(TESTS)
                .listFiles { file -> file.name.startsWith("DesignKit") }
                .orEmpty()
                .joinToString(separator = "\n") { file -> file.readText() }

        val missing =
            COMPONENT_FOLDERS
                .asSequence()
                .flatMap { folder -> File(folder).listFiles().orEmpty().asSequence() }
                .flatMap { file -> COMPONENT.findAll(file.readText()).map { match -> match.groupValues[1] } }
                .distinct()
                .filterNot { name -> name == ENDLESS || Regex("\\b$name\\b *[({]").containsMatchIn(kit) }
                .toList()

        assertEquals("Add them to DesignKitComponents.kt or DesignKitOverlays.kt", emptyList<String>(), missing)
    }

    private fun capture(isDark: Boolean) {
        val pictures = kitOverlays.associate { overlay -> overlay.name to picture(overlay, isDark) }

        RuntimeEnvironment.setQualifiers(KIT_SCREEN)

        runComposeUiTest {
            mainClock.autoAdvance = false
            setContent { KitTheme(isDark) { DesignKit(KitPictures(pictures)) } }
            settle()
            onNodeWithTag(DESIGN_KIT_TAG).captureRoboImage()
        }
    }

    private fun picture(
        overlay: KitOverlay,
        isDark: Boolean,
    ): ImageBitmap {
        lateinit var picture: ImageBitmap

        RuntimeEnvironment.setQualifiers("w400dp-h${overlay.screenHeight}dp-hdpi")

        runComposeUiTest {
            setContent {
                KitTheme(isDark) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                        overlay.content()
                    }
                }
            }

            waitForIdle()
            picture = onNode(isDialog() or isPopup()).captureToImage()
        }

        return picture
    }

    // The covers load on another thread. The clock takes the same steps on every run, so what moves stops in one place.
    private fun ComposeUiTest.settle() {
        repeat(SETTLE_FRAMES) {
            mainClock.advanceTimeByFrame()
            waitForIdle()
            Thread.sleep(FRAME_WAIT_MILLIS)
        }

        assertEquals(COVERS, onAllNodesWithTag(COVER_SUCCESS_TAG, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    private companion object {
        const val KIT_SCREEN = "w2660dp-h4000dp-hdpi"
        const val SETTLE_FRAMES = 90
        const val COVERS = 5

        // Its field takes the focus, and the kit would wait for ever for the cursor to stop blinking.
        const val ENDLESS = "CategoryNameDialog"
        const val FRAME_WAIT_MILLIS = 5L
        const val TESTS = "src/test/kotlin/eu/kanade/tachiyomi/core/ui/screenshots"
        const val MAIN = "src/main/kotlin/eu/kanade/tachiyomi/core/ui"
        val COMPONENT_FOLDERS = listOf("$MAIN/components", "$MAIN/cover")
        val COMPONENT = Regex("""@Composable\n(?:@.*\n)*fun ([A-Z]\w*)\(""")
    }
}

@Composable
private fun KitTheme(
    isDark: Boolean,
    content: @Composable () -> Unit,
) {
    TachiTheme(
        darkTheme = isDark,
        dynamicColor = false,
        theme = Themes.DEFAULT,
        nightMode = if (isDark) ThemeNightMode.DARK else ThemeNightMode.LIGHT,
        content = content,
    )
}
