package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_ALL_SOURCES_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_INCOGNITO_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_OPEN_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_PIN_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_SHEET_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_SHEET_TRUST_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_SHEET_UPDATE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_SOURCE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_TRUST_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_UNINSTALL_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_WEBSITE_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class ExtensionSheetTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ExtensionsEvent>()
    private val places = mutableListOf<String>()

    @Test
    fun `it says how much of the library comes from it and where it was installed from`() {
        show(SHEET_STATE)

        composeRule.onNodeWithTag(EXTENSION_SHEET_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("31 entries in the library").assertIsDisplayed()
        composeRule.onNodeWithText("Version 1.4.12, from the Keiyoushi repository").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSION_SOURCE_TAG + ILHA_SOURCE.id).assertDoesNotExist()
    }

    @Test
    fun `it closes before it opens the source, its settings or its site`() {
        show(SHEET_STATE)

        for (tag in listOf(EXTENSION_OPEN_TAG, EXTENSION_SETTINGS_TAG, EXTENSION_WEBSITE_TAG)) {
            composeRule.onNodeWithTag(tag).performScrollTo().performClick()
            composeRule.waitForIdle()
        }

        assertEquals(listOf("source 21", "settings 21", "https://ilha.example 21"), places)
        assertEquals(List(places.size) { ExtensionsEvent.DetailsClosed }, events)
    }

    @Test
    fun `its switches pin it and read it in private`() {
        show(SHEET_STATE)

        composeRule.onNodeWithTag(EXTENSION_PIN_TAG).assertIsOn().performClick()
        composeRule.onNodeWithTag(EXTENSION_INCOGNITO_TAG).assertIsOff().performClick()

        assertEquals(
            listOf(
                ExtensionsEvent.PinToggled(extension = ILHA, isPinned = false),
                ExtensionsEvent.IncognitoToggled(extension = ILHA, isIncognito = true),
            ),
            events,
        )
    }

    @Test
    fun `with several sources each language has its switch, and the settings ask for which`() {
        show(SHEET_STATE.copy(openId = NORTE.id))

        composeRule.onNodeWithText("English").performClick()
        composeRule.onNodeWithTag(EXTENSION_ALL_SOURCES_TAG).assertIsOff().performClick()
        composeRule.onNodeWithTag(EXTENSION_SETTINGS_TAG).performScrollTo().performClick()
        composeRule.onNode(hasText("Spanish") and hasAnyAncestor(isPopup())).performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("settings 33"), places)
        assertEquals(
            listOf(
                ExtensionsEvent.SourcesShown(sources = NORTE.sources.take(1), isShown = false),
                ExtensionsEvent.SourcesShown(sources = NORTE.sources, isShown = true),
                ExtensionsEvent.DetailsClosed,
            ),
            events,
        )
    }

    @Test
    fun `an update runs and is cancelled from here`() {
        show(SHEET_STATE)
        composeRule.onNodeWithTag(EXTENSION_SHEET_UPDATE_TAG).performClick()

        assertEquals(listOf<ExtensionsEvent>(ExtensionsEvent.Install(ILHA)), events)
    }

    @Test
    fun `a running update says its step and offers to stop it`() {
        show(SHEET_STATE.copy(steps = mapOf(ILHA.id to InstallStep.DOWNLOADING)))

        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(listOf<ExtensionsEvent>(ExtensionsEvent.CancelInstall(ILHA)), events)
    }

    @Test
    fun `one that is not trusted only offers to trust it or remove it`() {
        show(SHEET_STATE.copy(openId = ROGUE.id))

        composeRule.onNodeWithTag(EXTENSION_OPEN_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(EXTENSION_PIN_TAG).assertDoesNotExist()
        composeRule.onNodeWithTag(EXTENSION_SHEET_TRUST_TAG).performClick()
        composeRule.onNodeWithTag(EXTENSION_TRUST_CONFIRM_TAG).performClick()
        composeRule.onNodeWithTag(EXTENSION_UNINSTALL_TAG).performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                ExtensionsEvent.Trust(ROGUE),
                ExtensionsEvent.DetailsClosed,
                ExtensionsEvent.UninstallClicked(ROGUE),
            ),
            events,
        )
    }

    private fun show(state: ExtensionsUiState) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ExtensionsContent(
                    state = state,
                    repos = ONE_REPO_STATE,
                    onEvent = { events += it },
                    onRepoEvent = {},
                    onSourceClick = { source -> places += "source ${source.id}" },
                    onSourceSettingsClick = { source -> places += "settings ${source.id}" },
                    onWebsiteClick = { url, _, sourceId -> places += listOfNotNull(url, sourceId).joinToString(" ") },
                )
            }
        }
    }
}
