package eu.kanade.tachiyomi.feature.settings.screens

import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.settings.R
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
    @Config(qualifiers = "pt-rBR-w360dp-h640dp-xhdpi")
    fun `advanced screen uses Portuguese labels`() {
        show()

        composeRule.onNodeWithText(string(R.string.settings_advanced)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy)).assertIsDisplayed()
        composeRule.onNodeWithText(string(R.string.settings_import_legacy_summary)).assertIsDisplayed()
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
