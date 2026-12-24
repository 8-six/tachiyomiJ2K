package eu.kanade.tachiyomi.core.ui.components

import android.graphics.Insets
import android.view.View
import android.view.WindowInsets
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class EndsAboveBarTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var view: View? = null

    @Test
    fun `nothing is drawn behind the three button bar`() {
        composeRule.setContent {
            val current = LocalView.current

            SideEffect { view = current }

            Box(modifier = Modifier.fillMaxSize().background(Color.White)) {
                Box(modifier = Modifier.endsAboveNavigationBar().fillMaxSize().background(Color.Red))
            }
        }

        composeRule.runOnUiThread {
            val insets =
                WindowInsets
                    .Builder()
                    .setInsets(WindowInsets.Type.navigationBars(), Insets.of(0, 0, 0, BAR))
                    .build()

            checkNotNull(view).dispatchApplyWindowInsets(insets)
        }

        composeRule.waitForIdle()

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        val bottom = pixels.height - 1

        assertEquals(Color.Red, pixels[0, bottom - BAR])
        assertNotEquals(Color.Red, pixels[0, bottom])
    }

    private companion object {
        const val BAR = 48
    }
}
