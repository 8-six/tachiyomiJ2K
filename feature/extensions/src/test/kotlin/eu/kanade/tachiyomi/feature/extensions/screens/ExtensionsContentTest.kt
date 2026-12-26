package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_LANGUAGES_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_LANGUAGE_DIALOG_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_LANGUAGE_DONE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_REFRESH_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_SORT_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_UPDATE_ALL_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_ROW_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_TRUST_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLoadError
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionSection
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsMessage
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import eu.kanade.tachiyomi.feature.extensions.state.InstalledOrder
import eu.kanade.tachiyomi.feature.extensions.state.extension
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ExtensionsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ExtensionsEvent>()
    private val opened = mutableListOf<String>()
    private var settingsOpened = 0

    @Test
    fun `an available row opens its website and the untrusted dialog can uninstall`() {
        val site = extension("Site").copy(websiteUrl = "https://example.org/")
        val rogue = extension("Rogue", ExtensionState.UNTRUSTED)

        show(
            EXTENSIONS_STATE.copy(
                sections = listOf(ExtensionSection.Available(lang = "en", items = listOf(site, rogue))),
                steps = emptyMap(),
            ),
        )
        composeRule.onNodeWithContentDescription("Open in WebView").performClick()
        composeRule.onNodeWithText("Trust").performClick()
        composeRule.onNodeWithText("Uninstall").performClick()

        assertEquals(ExtensionsEvent.WebsiteClicked(url = "https://example.org/", title = "Site"), events[0])
        assertEquals(ExtensionsEvent.UninstallClicked(rogue), events[1])
    }

    @Test
    fun `groups, warnings and actions are shown`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("2 updates pending").assertIsDisplayed()
        composeRule.onNodeWithText("Installed").assertIsDisplayed()
        composeRule.onNodeWithText("Obsolete").assertIsDisplayed()
        composeRule.onNodeWithText("Trust").assertIsDisplayed()
        composeRule.onNodeWithText("Downloading").assertIsDisplayed()
    }

    @Test
    fun `update all, trust, install and refresh send their events`() {
        show(EXTENSIONS_STATE.copy(steps = emptyMap()))

        composeRule.onNodeWithTag(EXTENSIONS_UPDATE_ALL_TAG).performClick()
        composeRule.onNodeWithText("Trust").performClick()
        composeRule.onNodeWithTag(EXTENSION_TRUST_CONFIRM_TAG).performClick()
        composeRule.onAllNodesWithContentDescription("Update").onFirst().performClick()
        composeRule.onNodeWithTag(EXTENSIONS_REFRESH_TAG).performClick()

        assertEquals(ExtensionsEvent.UpdateAll, events[0])
        assertTrue(events[1] is ExtensionsEvent.Trust)
        assertTrue(events[2] is ExtensionsEvent.Install)
        assertEquals(ExtensionsEvent.Refreshed, events[3])
    }

    @Test
    fun `a running update offers cancel on its row and for the group`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithContentDescription("Cancel").performClick()
        composeRule.onNodeWithTag(EXTENSIONS_UPDATE_ALL_TAG).performClick()

        assertTrue(events[0] is ExtensionsEvent.CancelInstall)
        assertEquals(ExtensionsEvent.CancelUpdates, events[1])
    }

    @Test
    fun `the private installer adds instead of installs`() {
        show(EXTENSIONS_STATE.copy(isInstallingPrivately = true))

        composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).performScrollToNode(hasText("Webtoons"))
        composeRule.onAllNodesWithContentDescription("Add").onFirst().assertIsDisplayed()
    }

    @Test
    fun `the sort menu picks an order`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithTag(EXTENSIONS_SORT_TAG).performClick()
        composeRule.onNodeWithText("Recently installed").performClick()

        assertEquals(listOf(ExtensionsEvent.OrderPicked(InstalledOrder.RECENTLY_INSTALLED)), events)
    }

    @Test
    fun `a failed install offers retry`() {
        val failed = EXTENSIONS_STATE.copy(steps = mapOf(WEBTOONS.id to InstallStep.ERROR))

        show(failed)

        composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).performScrollToNode(hasText("Retry"))
        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf(ExtensionsEvent.Install(WEBTOONS)), events)
    }

    @Test
    fun `a message shows once and is marked shown`() {
        show(EXTENSIONS_STATE.copy(message = ExtensionsMessage.RepositoriesFailed(count = 2)))

        composeRule.onNodeWithText("2 repositories could not be read").assertIsDisplayed()
        assertTrue(ExtensionsEvent.MessageShown in events)
    }

    @Test
    fun `an installed row opens its details and an available one does not`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("Bato.to").performClick()
        composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).performScrollToNode(hasText("Webtoons"))
        composeRule.onNodeWithText("Webtoons").performClick()

        assertEquals(listOf(BATO.id), opened)
    }

    @Test
    fun `a running read lays its progress over the list without moving it`() {
        var state by mutableStateOf(EXTENSIONS_STATE.copy(isRefreshing = false))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) { ExtensionsPaneContent(state = state, onEvent = {}) }
        }

        val before = composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).getUnclippedBoundsInRoot()

        state = state.copy(isRefreshing = true)

        assertEquals(before, composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).getUnclippedBoundsInRoot())
    }

    @Test
    fun `a long press on an installed row asks to uninstall it`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("Bato.to").performTouchInput { longClick() }

        assertEquals(listOf(ExtensionsEvent.UninstallClicked(BATO)), events)
    }

    @Test
    fun `the uninstall dialog confirms and dismisses`() {
        show(EXTENSIONS_STATE.copy(confirmingUninstall = BATO, steps = emptyMap()))

        composeRule.onNodeWithText("Uninstall Bato.to?").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSIONS_UNINSTALL_CONFIRM_TAG).performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(
            listOf(ExtensionsEvent.UninstallConfirmed, ExtensionsEvent.UninstallDismissed),
            events,
        )
    }

    @Test
    fun `the language action opens the filter`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithTag(EXTENSIONS_LANGUAGES_TAG).performClick()

        assertEquals(listOf<ExtensionsEvent>(ExtensionsEvent.LanguagesClicked), events)
    }

    @Test
    fun `the language dialog checks the enabled languages and sends toggles`() {
        show(
            EXTENSIONS_STATE.copy(
                isPickingLanguages = true,
                availableLanguages = listOf("all", "en"),
                enabledLanguages = setOf("all", "en"),
            ),
        )

        composeRule.onNodeWithTag(EXTENSIONS_LANGUAGE_DIALOG_TAG).assertIsDisplayed()
        composeRule.onNodeWithTag("extensions_language_en").performClick()
        composeRule.onNodeWithTag(EXTENSIONS_LANGUAGE_DONE_TAG).performClick()

        assertEquals(
            listOf(
                ExtensionsEvent.LanguageToggled(language = "en", isEnabled = false),
                ExtensionsEvent.LanguagesDismissed,
            ),
            events,
        )
    }

    @Test
    fun `the language dialog says when there are no languages`() {
        show(
            EXTENSIONS_STATE.copy(
                isPickingLanguages = true,
                availableLanguages = emptyList(),
                enabledLanguages = emptySet(),
            ),
        )

        composeRule.onNodeWithText("No languages").assertIsDisplayed()
    }

    @Test
    fun `an empty list says so`() {
        show(ExtensionsUiState(isLoading = false))

        composeRule.onNodeWithText("No extensions found").assertIsDisplayed()
    }

    @Test
    fun `the settings action opens the extension settings`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithTag(EXTENSIONS_SETTINGS_TAG).performClick()

        assertEquals(1, settingsOpened)
    }

    @Test
    fun `an extension that failed to load says so and offers update and uninstall, not install`() {
        val broken =
            extension("Broken", ExtensionState.HAS_UPDATE).copy(loadError = ExtensionLoadError.COULD_NOT_LOAD)

        show(ExtensionsUiState(isLoading = false, sections = listOf(ExtensionSection.Updates(listOf(broken)))))

        composeRule.onNodeWithText("Could not load", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithContentDescription("Install").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Update").performClick()
        composeRule.onNodeWithText("Uninstall").performClick()

        assertEquals(
            listOf(ExtensionsEvent.Install(broken), ExtensionsEvent.UninstallClicked(broken)),
            events,
        )
    }

    @Test
    @Config(qualifiers = "w360dp-h800dp-280dpi", fontScale = 1f)
    fun `a two-line extension row is 48 dp and an untrusted warning can grow without cutting its text`() {
        val plain = extension("Plain")
        val rogue = extension("Rogue", ExtensionState.UNTRUSTED)

        show(
            ExtensionsUiState(
                isLoading = false,
                sections = listOf(ExtensionSection.Installed(listOf(plain, rogue), order = InstalledOrder.NAME)),
            ),
        )

        val plainRow = composeRule.onNodeWithTag(EXTENSION_ROW_TAG + plain.id).getUnclippedBoundsInRoot()
        val rogueRow = composeRule.onNodeWithTag(EXTENSION_ROW_TAG + rogue.id).getUnclippedBoundsInRoot()
        val warning = composeRule.onNodeWithText("Untrusted", useUnmergedTree = true).getUnclippedBoundsInRoot()

        assertEquals(48f, plainRow.height.value, 0.5f)
        assertTrue(rogueRow.height.value > 48f)
        assertTrue(warning.top >= rogueRow.top && warning.bottom <= rogueRow.bottom)
    }

    private fun show(state: ExtensionsUiState) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ExtensionsPaneContent(
                    state = state,
                    onEvent = { events += it },
                    onExtensionClick = { id -> opened += id },
                    onSettingsClick = { settingsOpened++ },
                )
            }
        }
    }
}
