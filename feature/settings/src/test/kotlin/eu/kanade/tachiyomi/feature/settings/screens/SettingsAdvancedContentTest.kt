package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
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
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class SettingsAdvancedContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `advanced screen shows the import item and forwards item and back clicks`() {
        var imports = 0
        var backs = 0

        show(onImportLegacy = { imports += 1 }, onBack = { backs += 1 })

        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy_summary)).assertIsDisplayed()

        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).performClick()
        composeRule.onNodeWithContentDescription(string(R.string.back)).performClick()

        assertEquals(1, imports)
        assertEquals(1, backs)
    }

    @Test
    fun `clear webview data asks first and confirms through the dialog`() {
        val events = mutableListOf<SettingsAdvancedEvent>()

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = {},
                    onBack = {},
                    state = SettingsAdvancedUiState(isClearWebViewConfirmVisible = true),
                    onEvent = { event -> events += event },
                )
            }
        }

        composeRule.onNodeWithText(string(R.string.clear_webview_data_summary)).performClick()
        composeRule.onNodeWithText(string(R.string.clear_webview_data_confirm)).assertIsDisplayed()
        composeRule.onNodeWithTag(SETTINGS_CLEAR_WEBVIEW_CONFIRM_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(
            listOf(SettingsAdvancedEvent.ClearWebViewRequested, SettingsAdvancedEvent.ClearWebViewConfirmed),
            events,
        )
    }

    @Test
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun `advanced screen uses Portuguese labels`() {
        show()

        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy_summary)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.clear_webview_data)).assertIsDisplayed()
    }

    private fun show(
        onImportLegacy: () -> Unit = {},
        onBack: () -> Unit = {},
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsAdvancedContent(
                    onImportLegacy = onImportLegacy,
                    onBack = onBack,
                )
            }
        }
    }

    private fun string(
        @StringRes id: Int,
    ): String = RuntimeEnvironment.getApplication().getString(id)
}
