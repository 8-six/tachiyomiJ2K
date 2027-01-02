@file:Suppress("ALL")

package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.*

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "pt-rBR-w900dp-h3600dp-320dpi")
class SystemMockTest {
    @get:Rule val rule = createComposeRule()

    private fun shot(name: String, dark: Boolean, width: Dp, content: @Composable ColumnScope.() -> Unit) {
        rule.setContent { Sheet(dark, width, content) }
        rule.waitForIdle()
        rule.onNodeWithTag("sheet").captureRoboImage(mockFile(name))
    }

    @Test fun n1() = shot("notificacoes", false, 856.dp) { Notifications() }
    @Test fun n2() = shot("notificacoes-escuro", true, 856.dp) { Notifications() }
    @Test fun w() = shot("widgets", false, 880.dp) { WidgetsBoard() }
    @Test fun o1() = shot("outros", false, 856.dp) { Others() }
    @Test fun o2() = shot("outros-escuro", true, 856.dp) { Others() }
}
