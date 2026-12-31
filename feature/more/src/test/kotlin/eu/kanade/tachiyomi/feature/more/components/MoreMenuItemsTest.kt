package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.more.screens.MoreActions
import eu.kanade.tachiyomi.feature.more.state.MoreUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class MoreMenuItemsTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()

    @Test
    fun `each entry closes the menu and then opens its page`() {
        show(isIncognito = false)

        listOf(MORE_MENU_SETTINGS_TAG, MORE_MENU_STATISTICS_TAG, MORE_MENU_ABOUT_TAG, MORE_MENU_HELP_TAG)
            .forEach { tag -> composeRule.onNodeWithTag(tag).performClick() }

        assertEquals(
            listOf("dismiss", "settings", "dismiss", "statistics", "dismiss", "about", "dismiss", "help"),
            calls,
        )
    }

    @Test
    fun `incognito flips the mode and keeps the menu open`() {
        show(isIncognito = true)

        composeRule.onNodeWithTag(MORE_MENU_INCOGNITO_TAG).performClick()

        assertEquals(listOf("incognito false"), calls)
    }

    @Test
    fun `the short menu has incognito and settings only`() {
        show(isIncognito = false, isShort = true)

        composeRule.onNodeWithTag(MORE_MENU_INCOGNITO_TAG).assertExists()
        composeRule.onNodeWithTag(MORE_MENU_SETTINGS_TAG).assertExists()
        listOf(MORE_MENU_STATISTICS_TAG, MORE_MENU_ABOUT_TAG, MORE_MENU_HELP_TAG)
            .forEach { tag -> composeRule.onNodeWithTag(tag).assertDoesNotExist() }
    }

    private fun show(
        isIncognito: Boolean,
        isShort: Boolean = false,
    ) {
        val actions =
            MoreActions(
                onIncognitoChange = { isEnabled -> calls += "incognito $isEnabled" },
                onDownloadsClick = { calls += "downloads" },
                onCategoriesClick = { calls += "categories" },
                onStatisticsClick = { calls += "statistics" },
                onSettingsClick = { calls += "settings" },
                onAboutClick = { calls += "about" },
                onHelpClick = { calls += "help" },
            )

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                Column {
                    MoreMenuItems(
                        state = MoreUiState(isIncognito = isIncognito),
                        actions = actions,
                        onDismiss = { calls += "dismiss" },
                        isShort = isShort,
                    )
                }
            }
        }
    }
}
