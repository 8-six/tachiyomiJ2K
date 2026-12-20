package eu.kanade.tachiyomi.feature.settings.screens

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.DEVICE_CHARGING
import eu.kanade.tachiyomi.core.preferences.DEVICE_ONLY_ON_WIFI
import eu.kanade.tachiyomi.feature.settings.state.SettingsEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryCategory
import eu.kanade.tachiyomi.feature.settings.state.SettingsLibraryState
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h1600dp-450dpi", fontScale = 0.85f)
class SettingsLibraryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<SettingsEvent>()

    @Test
    fun `a tap cycles a category through included, excluded and not set`() {
        show(SettingsLibraryState(categories = listOf(SettingsLibraryCategory(id = 7, name = "Reading"))))

        composeRule.onNodeWithText("Categories to update").performScrollTo().performClick()
        // Default, then Reading: Reading goes included, then excluded.
        composeRule.onNodeWithText("Reading").performClick()
        composeRule.onNodeWithText("Reading").performClick()
        composeRule.onNodeWithText("OK").performClick()

        assertEquals(
            SettingsEvent.UpdateCategoriesChanged(included = emptySet(), excluded = setOf("7")),
            events.last(),
        )
    }

    @Test
    fun `device restrictions are a set picked in a dialog`() {
        show(SettingsLibraryState())

        composeRule.onNodeWithText("Device restrictions").performScrollTo().performClick()
        composeRule.onNodeWithText("Charging").performClick()
        composeRule.onNodeWithText("OK").performClick()

        assertEquals(
            SettingsEvent.UpdateDeviceRestrictionsChanged(setOf(DEVICE_ONLY_ON_WIFI, DEVICE_CHARGING)),
            events.last(),
        )
    }

    @Test
    fun `manual updates hide the device restrictions, as in j2k`() {
        show(SettingsLibraryState(updateInterval = 0))

        composeRule.onNodeWithText("Manual").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("Device restrictions").assertCountEquals(0)
    }

    @Test
    fun `webhook url is hidden until the webhook switch is on`() {
        show(SettingsLibraryState(isWebhookEnabled = false))

        composeRule.onNodeWithText("Webhook").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Webhook URL").assertDoesNotExist()
    }

    @Test
    fun `webhook switch sends its new value and shows the stored url`() {
        show(SettingsLibraryState(isWebhookEnabled = true, webhookUrl = "https://example.com/hook"))

        composeRule.onNodeWithText("Webhook URL").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("https://example.com/hook").assertIsDisplayed()
        composeRule.onNodeWithText("Webhook").performScrollTo().performClick()

        assertEquals(SettingsEvent.WebhookChanged(false), events.last())
    }

    @Test
    fun `webhook url opens a dialog and saves the typed url`() {
        show(SettingsLibraryState(isWebhookEnabled = true, webhookUrl = "https://old.example/hook"))

        composeRule.onNodeWithText("Webhook URL").performScrollTo().performClick()
        composeRule.onNodeWithTag(SETTINGS_WEBHOOK_URL_FIELD_TAG).performTextReplacement("https://example.com/hook")
        composeRule.onNodeWithTag(SETTINGS_WEBHOOK_URL_SAVE_TAG).assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(SettingsEvent.WebhookUrlChanged("https://example.com/hook"), events.last())
    }

    @Test
    fun `a changed webhook url offers restore`() {
        show(
            SettingsLibraryState(isWebhookEnabled = true, webhookUrl = "https://example.com/hook"),
            modifiedKeys = setOf(SettingsItems.webhookUrl.key),
        )

        composeRule.onNodeWithContentDescription("Restore default").performScrollTo().performClick()

        assertEquals(SettingsEvent.RestoreDefault(SettingsItems.webhookUrl.key), events.last())
    }

    @Test
    fun `edit categories leaves the page through its event`() {
        show(SettingsLibraryState(categories = listOf(SettingsLibraryCategory(id = 1, name = "Reading"))))

        composeRule.onNodeWithText("Edit categories").performScrollTo().performClick()

        assertEquals(SettingsEvent.EditCategories, events.last())
    }

    private fun show(
        library: SettingsLibraryState,
        modifiedKeys: Set<String> = emptySet(),
    ) {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                SettingsLibraryContent(
                    state = SettingsUiState(library = library, modifiedKeys = modifiedKeys),
                    onEvent = events::add,
                    onBack = {},
                )
            }
        }
    }
}
