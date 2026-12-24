package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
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
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class TachiLargeScaffoldTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a page's title starts where the tabs' titles do`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiLargeScaffold(title = "Settings", navigationIcon = {}) { padding ->
                    Text(
                        "First row",
                        modifier = Modifier.padding(padding).size(width = 200.dp, height = 48.dp).testTag("first"),
                    )
                }
            }
        }

        val title = composeRule.onNodeWithText("Settings").getBoundsInRoot()
        val first = composeRule.onNodeWithTag("first").getBoundsInRoot()

        assertEquals(108f, title.top.value, 0.5f)
        assertEquals((title.bottom + 12.dp).value, first.top.value, 0.5f)
    }
}
