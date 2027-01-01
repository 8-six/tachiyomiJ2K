package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertHeightIsEqualTo
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.assertWidthIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.designsystem.theme.TachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.settingRow
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import eu.kanade.tachiyomi.core.ui.R as UiR

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class SettingsRowTest {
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

    @Test
    fun `the rows follow the density while a click keeps a 48 dp touch target`() {
        composeRule.setContent {
            Column {
                ThemeDensity.entries.forEach { density ->
                    TachiTheme(density = density, dynamicColor = false) {
                        TachiSettingRow(
                            modifier = Modifier.testTag(density.name).clickable(onClick = {}),
                        ) {
                            Text(text = density.name)
                        }
                    }
                }
            }
        }

        ThemeDensity.entries.forEach { density ->
            val height = TachiSpacing.forDensity(density).settingRow
            val touchHeight = if (height < TachiTokens.TouchTarget) TachiTokens.TouchTarget else height

            composeRule
                .onNodeWithTag(density.name)
                .assertHeightIsEqualTo(height)
                .assertTouchHeightIsEqualTo(touchHeight)
        }
    }

    @Test
    fun `a clickable row has the compact height and a 48 dp touch target`() {
        val action = string(R.string.language)
        val toggle = string(R.string.pref_manage_notifications)

        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                Column {
                    SettingsActionRow(
                        item = SettingsItems.appLanguage,
                        onClick = {},
                        marks = SettingsMarks(),
                    )
                    SettingsSwitchRow(
                        item = SettingsItems.manageNotifications,
                        checked = false,
                        onCheckedChange = {},
                        marks = SettingsMarks(),
                    )
                }
            }
        }

        listOf(action, toggle).forEach { title ->
            composeRule
                .onNodeWithText(title)
                .assertHeightIsEqualTo(compactHeight())
                .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
        }
    }

    @Test
    fun `the compact rows still deliver a click and a toggle`() {
        var actionClicks = 0
        var toggleChanges = 0

        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                Column {
                    SettingsActionRow(
                        item = SettingsItems.appLanguage,
                        onClick = { actionClicks++ },
                        marks = SettingsMarks(),
                    )
                    SettingsSwitchRow(
                        item = SettingsItems.manageNotifications,
                        checked = false,
                        onCheckedChange = { toggleChanges++ },
                        marks = SettingsMarks(),
                    )
                }
            }
        }

        composeRule.onNodeWithText(string(R.string.language)).performClick()
        composeRule.onNodeWithText(string(R.string.pref_manage_notifications)).performClick()

        assertEquals(1, actionClicks)
        assertEquals(1, toggleChanges)
    }

    @Test
    fun `compact switch rows with restore room keep the compact height and a 48 dp touch target`() {
        val title = string(R.string.pref_manage_notifications)
        val restore = string(UiR.string.ui_restore_default_, string(UiR.string.ui_switch_on))
        var control: Dp = 0.dp

        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                control = TachiSpacing.forDensity(ThemeDensity.COMPACT).control
                Column {
                    SettingsSwitchRow(
                        item = SettingsItems.manageNotifications,
                        checked = false,
                        onCheckedChange = {},
                        marks = SettingsMarks(),
                        keepsRestoreRoom = true,
                    )
                    SettingsSwitchRow(
                        item = SettingsItems.manageNotifications,
                        checked = false,
                        onCheckedChange = {},
                        marks = SettingsMarks(modifiedKeys = setOf(SettingsItems.manageNotifications.key)),
                        keepsRestoreRoom = true,
                    )
                }
            }
        }

        val rows = composeRule.onAllNodesWithText(title, substring = true)

        repeat(2) { index ->
            rows[index]
                .assertHeightIsEqualTo(compactHeight())
                .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
        }

        composeRule
            .onNodeWithContentDescription(restore)
            .assertWidthIsEqualTo(control)
            .assertHeightIsEqualTo(control)
            .assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-280dpi", fontScale = 1f)
    fun `a two-line settings row with its icon is 64 dp and keeps the icon room equal on every side`() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                TachiSettingRow(
                    modifier = Modifier.testTag("row"),
                    leadingRoom = 14.dp,
                    leadingContent = { Box(modifier = Modifier.size(36.dp).testTag("icon")) },
                    supportingContent = { Text(text = "Summary", modifier = Modifier.testTag("summary")) },
                ) {
                    Text(text = "Title", modifier = Modifier.testTag("title"))
                }
            }
        }

        val row = composeRule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        val icon = composeRule.onNodeWithTag("icon", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("title", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val summary = composeRule.onNodeWithTag("summary", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue(row.height.value >= 64f && title.top >= row.top && summary.bottom <= row.bottom)
        assertEquals(64f, row.height.value, 1f)
        assertEquals(14f, (icon.left - row.left).value, 1f)
        assertEquals(14f, (icon.top - row.top).value, 1f)
        assertEquals(14f, (row.bottom - icon.bottom).value, 1f)
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-280dpi", fontScale = 1.3f)
    fun `a two-line settings row grows at a large font without cutting its text in the smallest density`() {
        composeRule.setContent {
            TachiTheme(density = ThemeDensity.COMPACT, dynamicColor = false) {
                TachiSettingRow(
                    modifier = Modifier.testTag("row").clickable(onClick = {}),
                    leadingContent = { Box(modifier = Modifier.size(36.dp).testTag("icon")) },
                    supportingContent = { Text(text = "Summary", modifier = Modifier.testTag("summary")) },
                ) {
                    Text(text = "Title", modifier = Modifier.testTag("title"))
                }
            }
        }

        val row = composeRule.onNodeWithTag("row").getUnclippedBoundsInRoot()
        val title = composeRule.onNodeWithTag("title", useUnmergedTree = true).getUnclippedBoundsInRoot()
        val summary = composeRule.onNodeWithTag("summary", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertTrue(row.height.value > compactHeight().value)
        assertTrue(row.height.value >= TachiTokens.TouchTarget.value)
        assertTrue(title.top >= row.top && title.bottom <= row.bottom)
        assertTrue(summary.top >= row.top && summary.bottom <= row.bottom)
    }

    private fun compactHeight(): Dp = TachiSpacing.forDensity(ThemeDensity.COMPACT).settingRow

    @Composable
    private fun Row(
        name: String,
        summary: String?,
    ) {
        TachiSettingRow(
            modifier = Modifier.testTag(name),
            leadingRoom = 20.dp,
            leadingContent = { Box(modifier = Modifier.size(24.dp).testTag("icon $name")) },
            supportingContent = summary?.let { text -> { Text(text) } },
        ) {
            Text(name)
        }
    }

    private fun string(
        @StringRes id: Int,
        vararg args: Any,
    ): String =
        RuntimeEnvironment
            .getApplication()
            .getString(id, *args)
}
