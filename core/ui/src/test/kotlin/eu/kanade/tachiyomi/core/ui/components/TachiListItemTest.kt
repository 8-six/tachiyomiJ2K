package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TachiListItemTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the rows follow the density while a click keeps a 48 dp touch target`() {
        composeRule.setContent {
            Column {
                ThemeDensity.entries.forEach { density ->
                    TachiTheme(density = density, dynamicColor = false) {
                        TachiListItem(
                            modifier = Modifier.testTag(density.name).clickable(onClick = {}),
                        ) {
                            Text(text = density.name)
                        }
                    }
                }
            }
        }

        ThemeDensity.entries.forEach { density ->
            val height = TachiSpacing.forDensity(density).rowHeight
            val touchHeight = if (height < TachiTokens.TouchTarget) TachiTokens.TouchTarget else height

            composeRule
                .onNodeWithTag(density.name)
                .assertHeightIsEqualTo(height)
                .assertTouchHeightIsEqualTo(touchHeight)
        }
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-280dpi", fontScale = 1f)
    fun `one-line and two-line rows are 48 dp at the default density without cutting their text`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    TachiListItem(
                        modifier = Modifier.testTag("one"),
                    ) {
                        Text(text = "Row", modifier = Modifier.testTag("one text"))
                    }

                    TachiListItem(
                        modifier = Modifier.testTag("two"),
                        supportingContent = { Text(text = "Summary", modifier = Modifier.testTag("two summary")) },
                    ) {
                        Text(text = "Title", modifier = Modifier.testTag("two title"))
                    }
                }
            }
        }

        val one = composeRule.onNodeWithTag("one").getUnclippedBoundsInRoot()
        val oneText = composeRule.onNodeWithTag("one text", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val two = composeRule.onNodeWithTag("two").getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("two title", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val summary = composeRule.onNodeWithTag("two summary", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertEquals(48f, one.height.value, 0.5f)
        assertEquals(48f, two.height.value, 0.5f)
        assertTrue(oneText.top >= one.top && oneText.bottom <= one.bottom)
        assertTrue(title.top >= two.top && summary.bottom <= two.bottom)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-280dpi", fontScale = 1.3f)
    fun `a two-line row grows at a large font in the smallest density without cutting its text`() {
        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                TachiListItem(
                    modifier = Modifier.testTag("row").clickable(onClick = {}),
                    supportingContent = { Text(text = "Summary", modifier = Modifier.testTag("summary")) },
                ) {
                    Text(text = "Title", modifier = Modifier.testTag("title"))
                }
            }
        }

        val row = composeRule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("title", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val summary = composeRule.onNodeWithTag("summary", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue(row.height.value > TachiSpacing.forDensity(ThemeDensity.COMPACT).rowHeight.value)
        assertTrue(row.height.value >= TachiTokens.TouchTarget.value)
        assertTrue(title.top >= row.top && summary.bottom <= row.bottom)
    }

    @Test
    fun `a clickable row delivers its click`() {
        var clicks = 0

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiListItem(
                    modifier = Modifier.testTag("row").clickable { clicks++ },
                ) {
                    Text(text = "Row")
                }
            }
        }

        composeRule.onNodeWithTag("row").performClick()

        assertEquals(1, clicks)
    }
}
