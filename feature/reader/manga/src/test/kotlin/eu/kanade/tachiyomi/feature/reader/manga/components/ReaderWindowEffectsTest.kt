package eu.kanade.tachiyomi.feature.reader.manga.components

import android.app.Activity
import android.content.pm.ActivityInfo
import android.view.Window
import android.view.WindowManager
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.ReaderSystemWindowEffects
import eu.kanade.tachiyomi.feature.reader.shared.components.ReaderBrightnessEffect
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
class ReaderWindowEffectsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private var isOpen by mutableStateOf(false)
    private var changes = 0
    private lateinit var activity: Activity
    private val window: Window get() = activity.window

    // Each change lays the window out again, on the frame the reader opens or closes in.
    @Test
    fun `a reader with the default settings leaves the window's attributes alone`() {
        show {
            ReaderWindow(brightness = null, isHdr = false, orientation = ReaderOrientation.FREE)
        }

        open(true)
        open(false)

        assertEquals(0, changes)
    }

    @Test
    fun `chosen settings change the window and are undone when the reader leaves`() {
        show {
            ReaderWindow(brightness = 0.4f, isHdr = true, orientation = ReaderOrientation.LANDSCAPE)
        }

        open(true)

        assertEquals(0.4f, window.attributes.screenBrightness)
        assertEquals(ActivityInfo.COLOR_MODE_HDR, window.colorMode)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE, activity.requestedOrientation)

        open(false)

        assertEquals(WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE, window.attributes.screenBrightness)
        assertEquals(ActivityInfo.COLOR_MODE_DEFAULT, window.colorMode)
        assertEquals(ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED, activity.requestedOrientation)
    }

    private fun open(isShown: Boolean) {
        isOpen = isShown
        composeRule.waitForIdle()
    }

    private fun show(reader: @Composable () -> Unit) {
        composeRule.setContent {
            activity = checkNotNull(LocalActivity.current)

            if (isOpen) reader()
        }

        composeRule.runOnIdle {
            window.callback = countingCallback(window.callback)
        }
    }

    private fun countingCallback(original: Window.Callback): Window.Callback =
        Proxy.newProxyInstance(
            Window.Callback::class.java.classLoader,
            arrayOf(Window.Callback::class.java),
        ) { _, method, arguments ->
            if (method.name == "onWindowAttributesChanged") changes++

            method.invoke(original, *arguments.orEmpty())
        } as Window.Callback

    @Composable
    private fun ReaderWindow(
        brightness: Float?,
        isHdr: Boolean,
        orientation: ReaderOrientation,
    ) {
        ReaderSystemWindowEffects(
            isKeepScreenOn = false,
            isSystemBarsHidden = true,
            orientation = orientation,
        )
        ReaderBrightnessEffect(windowBrightness = brightness)
        ReaderHdrEffect(isHdr = isHdr)
    }
}
