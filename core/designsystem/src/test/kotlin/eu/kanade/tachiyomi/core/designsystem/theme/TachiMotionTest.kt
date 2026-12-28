package eu.kanade.tachiyomi.core.designsystem.theme

import android.provider.Settings
import androidx.compose.animation.core.snap
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class TachiMotionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val resolver = RuntimeEnvironment.getApplication().contentResolver

    @After
    fun restoreAnimatorScale() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, DEFAULT_SCALE)
    }

    @Test
    fun `system animator scale zero disables animations`() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, ZERO_SCALE)

        assertTrue(TachiMotion.systemAnimationsDisabled(resolver))
    }

    @Test
    fun `system animator scale one keeps animations enabled`() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, DEFAULT_SCALE)

        assertFalse(TachiMotion.systemAnimationsDisabled(resolver))
    }

    @Test
    fun `reduced motion collapses durations to zero`() {
        assertEquals(0, TachiMotion.durationMillis(baseMillis = 200, reduceMotion = true))
        assertEquals(200, TachiMotion.durationMillis(baseMillis = 200, reduceMotion = false))
    }

    @Test
    fun `theme expose reduce motion from the preference`() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, DEFAULT_SCALE)
        var isReduceMotionEnabled by mutableStateOf(true)

        composeRule.setContent {
            TachiTheme(dynamicColor = false, reduceMotion = isReduceMotionEnabled) {
                val isReduced = LocalReduceMotion.current

                Text(if (isReduced) "reduced" else "animated")
            }
        }

        composeRule.onNodeWithText("reduced").assertExists()
        composeRule.runOnIdle { isReduceMotionEnabled = false }
        composeRule.onNodeWithText("animated").assertExists()
    }

    @Test
    fun `system animator scale zero reduces motion even without the preference`() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, ZERO_SCALE)

        composeRule.setContent {
            TachiTheme(dynamicColor = false, reduceMotion = false) {
                val isReduced = LocalReduceMotion.current

                Text(if (isReduced) "reduced" else "animated")
            }
        }

        composeRule.onNodeWithText("reduced").assertExists()
    }

    @Test
    fun `theme uses standard motion, and none when it is reduced`() {
        Settings.Global.putFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, DEFAULT_SCALE)
        var isReduceMotionEnabled by mutableStateOf(false)
        var scheme: MotionScheme? = null

        composeRule.setContent {
            TachiTheme(dynamicColor = false, reduceMotion = isReduceMotionEnabled) {
                scheme = MaterialTheme.motionScheme
            }
        }

        composeRule.runOnIdle {
            assertEquals(MotionScheme.standard()::class, checkNotNull(scheme)::class)
            isReduceMotionEnabled = true
        }

        composeRule.runOnIdle {
            assertEquals(snap<Float>(), checkNotNull(scheme).defaultSpatialSpec<Float>())
        }
    }

    private companion object {
        const val DEFAULT_SCALE = 1f
        const val ZERO_SCALE = 0f
    }
}
