package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTouchHeightIsEqualTo
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_APP_INFO_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_INCOGNITO_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_TRUST_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_UNINSTALL_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_WARNING_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionDetailsUiState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsMessage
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
class ExtensionDetailsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val events = mutableListOf<ExtensionDetailsEvent>()
    private val settings = mutableListOf<Long>()
    private var backs = 0

    @Test
    fun `the header shows the facts and the shared package actions`() {
        show(DETAILS_STATE)

        composeRule.onNodeWithText("Version: 1.4.12").assertIsDisplayed()
        composeRule.onNodeWithText("Language: All").assertIsDisplayed()
        composeRule.onNodeWithText("18+").assertIsDisplayed()
        composeRule.onNodeWithText("Uninstall").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSION_APP_INFO_TAG).assertIsDisplayed()
        composeRule.onNodeWithText("Sources").assertIsDisplayed()
    }

    @Test
    fun `the header buttons shrink with the compact density and keep a 48 dp touch target`() {
        show(DETAILS_STATE, density = ThemeDensity.COMPACT)

        val uninstall = composeRule.onNodeWithTag(EXTENSION_UNINSTALL_TAG)
        val appInfo = composeRule.onNodeWithTag(EXTENSION_APP_INFO_TAG)

        assertTrue(uninstall.getUnclippedBoundsInRoot().height.value < TachiTokens.TouchTarget.value)
        assertTrue(appInfo.getUnclippedBoundsInRoot().height.value < TachiTokens.TouchTarget.value)
        uninstall.assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
        appInfo.assertTouchHeightIsEqualTo(TachiTokens.TouchTarget)
    }

    @Test
    fun `the buttons, a source switch and its settings send their events`() {
        show(DETAILS_STATE)

        composeRule.onNodeWithTag(EXTENSION_UNINSTALL_TAG).performClick()
        composeRule.onNodeWithTag(EXTENSION_APP_INFO_TAG).performClick()
        composeRule.onNodeWithContentDescription("Update").performClick()
        composeRule.onNodeWithText("Portuguese (Brazil)").performClick()
        composeRule.onAllNodesWithContentDescription("Settings of MangaDex")[0].performClick()

        assertEquals(
            listOf(
                ExtensionDetailsEvent.UninstallClicked,
                ExtensionDetailsEvent.AppInfoClicked,
                ExtensionDetailsEvent.UpdateClicked,
                ExtensionDetailsEvent.SourceToggled(sourceId = 2L, isEnabled = true),
            ),
            events,
        )
        assertEquals(listOf(1L), settings)
    }

    @Test
    fun `the incognito switch shows its state and sends the opposite`() {
        show(DETAILS_STATE.copy(isIncognito = true))

        composeRule.onNodeWithText("Pause reading history for extension").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSION_INCOGNITO_TAG).assertIsOn().performClick()

        assertEquals(listOf(ExtensionDetailsEvent.IncognitoToggled(isEnabled = false)), events)
    }

    @Test
    fun `a private copy offers Remove without app info and warns when obsolete`() {
        show(OBSOLETE_STATE)

        composeRule.onNodeWithText("Remove").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSION_WARNING_TAG).assertIsDisplayed()
        assertEquals(0, composeRule.onAllNodesWithContentDescription("App info").fetchSemanticsNodes().size)
    }

    @Test
    fun `an untrusted extension offers Trust and warns`() {
        show(UNTRUSTED_STATE)

        composeRule.onNodeWithText("Trust").performClick()
        composeRule.onNodeWithTag(EXTENSION_TRUST_CONFIRM_TAG).performClick()
        composeRule.onNodeWithTag(EXTENSION_WARNING_TAG).assertIsDisplayed()
        assertEquals(listOf<ExtensionDetailsEvent>(ExtensionDetailsEvent.TrustClicked), events)
    }

    @Test
    fun `the uninstall dialog confirms and dismisses`() {
        show(DETAILS_STATE.copy(isConfirmingUninstall = true))

        composeRule.onNodeWithText("Uninstall MangaDex?").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSION_UNINSTALL_CONFIRM_TAG).performClick()
        composeRule.onNodeWithText("Cancel").performClick()

        assertEquals(
            listOf(ExtensionDetailsEvent.UninstallConfirmed, ExtensionDetailsEvent.UninstallDismissed),
            events,
        )
    }

    @Test
    fun `the incognito and source rows shrink with the compact density`() {
        var density by mutableStateOf(ThemeDensity.COMFORTABLE)

        composeRule.setContent {
            TachiTheme(density = density, darkTheme = false, dynamicColor = false) {
                ExtensionDetailsContent(
                    state = DETAILS_STATE,
                    onEvent = { events += it },
                    onBack = { backs++ },
                    onSourceSettingsClick = { sourceId, _ -> settings += sourceId },
                )
            }
        }

        val incognitoComfortable = composeRule.onNodeWithTag(EXTENSION_INCOGNITO_TAG).getUnclippedBoundsInRoot().height
        val sourceComfortable = composeRule.onNodeWithText("Portuguese (Brazil)").getUnclippedBoundsInRoot().height

        composeRule.runOnIdle { density = ThemeDensity.COMPACT }

        val incognitoCompact = composeRule.onNodeWithTag(EXTENSION_INCOGNITO_TAG).getUnclippedBoundsInRoot().height
        val sourceCompact = composeRule.onNodeWithText("Portuguese (Brazil)").getUnclippedBoundsInRoot().height

        assertTrue(incognitoCompact < incognitoComfortable)
        assertTrue(sourceCompact < sourceComfortable)
    }

    @Test
    fun `a hidden source shows its switch off`() {
        show(DETAILS_STATE)

        composeRule.onNodeWithText("Portuguese (Brazil)").assertIsOff()
    }

    @Test
    fun `the menu sends open repo, enable all, disable all and clear cookies`() {
        show(DETAILS_STATE)

        val actions =
            listOf(
                EXTENSION_OPEN_REPO_TAG to ExtensionDetailsEvent.OpenRepoClicked,
                EXTENSION_ENABLE_ALL_TAG to ExtensionDetailsEvent.EnableAllClicked,
                EXTENSION_DISABLE_ALL_TAG to ExtensionDetailsEvent.DisableAllClicked,
                EXTENSION_CLEAR_COOKIES_TAG to ExtensionDetailsEvent.ClearCookiesClicked,
            )

        actions.forEach { (tag, _) ->
            composeRule.onNodeWithTag(EXTENSION_DETAILS_MORE_TAG).performClick()
            composeRule.onNodeWithTag(tag).performClick()
        }

        assertEquals(actions.map { (_, event) -> event }, events)
    }

    @Test
    fun `the menu hides open repo when the repository is unknown`() {
        show(DETAILS_STATE.copy(details = DETAILS_STATE.details?.copy(repoUrl = null)))

        composeRule.onNodeWithTag(EXTENSION_DETAILS_MORE_TAG).performClick()

        assertEquals(0, composeRule.onAllNodesWithText("Open source repo").fetchSemanticsNodes().size)
        composeRule.onNodeWithTag(EXTENSION_CLEAR_COOKIES_TAG).assertIsDisplayed()
    }

    @Test
    fun `cookies cleared counts the cookies`() {
        show(DETAILS_STATE.copy(message = ExtensionsMessage.CookiesCleared(count = 3)))

        composeRule.onNodeWithText("3 cookies cleared").assertIsDisplayed()
    }

    @Test
    fun `a gone extension closes the screen and a message shows once`() {
        show(DETAILS_STATE.copy(isGone = true, message = ExtensionsMessage.UninstallFailed("MangaDex")))

        composeRule.onNodeWithText("Could not uninstall MangaDex").assertIsDisplayed()
        assertTrue(ExtensionDetailsEvent.MessageShown in events)
        assertEquals(1, backs)
    }

    private fun show(
        state: ExtensionDetailsUiState,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        composeRule.setContent {
            TachiTheme(density = density, darkTheme = false, dynamicColor = false) {
                ExtensionDetailsContent(
                    state = state,
                    onEvent = { events += it },
                    onBack = { backs++ },
                    onSourceSettingsClick = { sourceId, _ -> settings += sourceId },
                )
            }
        }
    }
}
