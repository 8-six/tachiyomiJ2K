package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class SettingsListItemTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `a summary that wraps leaves the icon where a one-line row has it`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    Row(name = "short", summary = null)
                    Row(name = "long", summary = "Words that wrap over several lines ".repeat(6))
                }
            }
        }

        val short = composeRule.onNodeWithTag("icon short", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val rowTop = composeRule.onNodeWithTag("long").getUnclippedBoundsInRoot().top
        val long = composeRule.onNodeWithTag("icon long", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertEquals(short.left.value, long.left.value, 0f)
        assertEquals(short.top.value, (long.top - rowTop).value, 0.5f)
    }

    @Composable
    private fun Row(
        name: String,
        summary: String?,
    ) {
        SettingsListItem(
            modifier = Modifier.testTag(name),
            leadingContent = { Box(modifier = Modifier.size(24.dp).testTag("icon $name")) },
            supportingContent = summary?.let { text -> { Text(text) } },
        ) {
            Text(name)
        }
    }
}
