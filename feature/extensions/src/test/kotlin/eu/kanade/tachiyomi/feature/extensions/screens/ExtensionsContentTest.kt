package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasStateDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DRAWER_STRIP_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_FILTER_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_LIST_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_MIGRATION_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_MORE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_REFRESH_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_SETTINGS_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSIONS_UPDATE_ALL_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_LANGUAGE_TAG
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_TRUST_CONFIRM_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionLoadError
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsMessage
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState
import eu.kanade.tachiyomi.feature.extensions.state.InstallProgress
import eu.kanade.tachiyomi.feature.extensions.state.InstallStep
import eu.kanade.tachiyomi.feature.extensions.state.InstalledOrder
import eu.kanade.tachiyomi.feature.extensions.state.KindFilter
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
    private val websites = mutableListOf<String>()
    private var migrated = emptyList<WorkKey>()

    @Test
    fun `the page shows what is on the device and what is wrong with it, and the rest waits in the drawer`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("Komga and MangaDex have new versions").assertIsDisplayed()
        composeRule.onNodeWithText("Untrusted").assertIsDisplayed()
        composeRule.onNodeWithText("Not installed, 4 entries in the library").assertIsDisplayed()
        composeRule.onNodeWithText("Bato.to").assertIsDisplayed()
        composeRule.onNodeWithText("Webtoons").assertDoesNotExist()

        openDrawer()
        composeRule.onNodeWithText("Webtoons").assertIsDisplayed()
        composeRule.onNodeWithTag(EXTENSION_LANGUAGE_TAG + "en").assert(hasStateDescription("Expanded"))
        composeRule.onNodeWithTag(EXTENSION_LANGUAGE_TAG + "es").assert(hasStateDescription("Collapsed"))
        composeRule.onNodeWithText("Fuente 1").assertDoesNotExist()
    }

    @Test
    fun `a language folds, and does not during a search`() {
        var state by mutableStateOf(EXTENSIONS_STATE)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsContent(state = state, repos = ONE_REPO_STATE, onEvent = { events += it }, onRepoEvent = {})
            }
        }

        openDrawer()
        composeRule.onNodeWithTag(EXTENSION_LANGUAGE_TAG + "es").performClick()
        assertEquals(listOf(ExtensionsEvent.GroupToggled("available:es")), events)

        state = state.copy(query = "a")
        composeRule.onNodeWithTag(EXTENSION_LANGUAGE_TAG + "es").assertHasNoClickAction()
        composeRule.onNodeWithText("Fuente 1").assertExists()
    }

    @Test
    fun `a search finds what is installed and what is not on the same page, without the drawer`() {
        show(EXTENSIONS_STATE.copy(query = "a"))

        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).assertDoesNotExist()
        composeRule.onNodeWithText("Bato.to").assertIsDisplayed()
        composeRule.onNodeWithText("Webtoons").assertIsDisplayed()
    }

    @Test
    fun `the strip says what is being installed and cancels it`() {
        show(
            EXTENSIONS_STATE.copy(
                installing = InstallProgress(name = "Webtoons", isUpdate = false, position = 2, total = 3),
            ),
        )

        composeRule.onNodeWithText("Installing Webtoons").assertIsDisplayed()
        composeRule.onNodeWithText("2 of 3").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Cancel").performClick()

        assertEquals(listOf<ExtensionsEvent>(ExtensionsEvent.CancelInstalls), events)
    }

    @Test
    fun `with nothing new the strip offers the catalogue, and nothing to install needs no strip`() {
        var state by mutableStateOf(EXTENSIONS_STATE.copy(groups = ExtensionGroups(installed = listOf(BATO))))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsContent(state = state, repos = ONE_REPO_STATE, onEvent = {}, onRepoEvent = {})
            }
        }

        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).assertDoesNotExist()

        state = state.copy(groups = EXTENSIONS_STATE.groups.copy(installed = listOf(BATO)))
        composeRule.onNodeWithText("Install extensions").assertIsDisplayed()
    }

    @Test
    fun `update, trust, migrate, install and the website do what they say`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithTag(EXTENSIONS_UPDATE_ALL_TAG).performClick()
        composeRule.onNodeWithText("Trust").performClick()
        composeRule.onNodeWithTag(EXTENSION_TRUST_CONFIRM_TAG).performClick()
        composeRule.onNodeWithText("Migrate").performClick()
        openDrawer()
        composeRule.onNodeWithContentDescription("Open in WebView").performClick()
        composeRule.onAllNodesWithContentDescription("Install")[1].performClick()

        assertEquals(
            listOf(ExtensionsEvent.UpdateAll, ExtensionsEvent.Trust(ROGUE), ExtensionsEvent.Install(WEBTOONS)),
            events,
        )
        assertEquals(MARE.works, migrated)
        assertEquals(listOf("https://www.webtoons.com"), websites)
    }

    @Test
    fun `the untrusted dialog can uninstall`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("Trust").performClick()
        composeRule.onNodeWithText("Uninstall").performClick()

        assertEquals(listOf(ExtensionsEvent.UninstallClicked(ROGUE)), events)
    }

    @Test
    fun `each update has its own button, and cancel while it runs`() {
        show(EXTENSIONS_STATE.copy(steps = mapOf(KOMGA.id to InstallStep.DOWNLOADING)))

        composeRule.onNodeWithText("Downloading").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Cancel").performClick()
        composeRule.onNode(hasText("Update") and hasAnyAncestor(hasTestTag(EXTENSIONS_LIST_TAG))).performClick()

        assertEquals(listOf(ExtensionsEvent.CancelInstall(KOMGA), ExtensionsEvent.Install(OUTDATED)), events)
    }

    @Test
    fun `the private installer adds instead of installs`() {
        show(EXTENSIONS_STATE.copy(isInstallingPrivately = true))
        openDrawer()

        composeRule.onAllNodesWithContentDescription("Add").onFirst().assertIsDisplayed()
    }

    @Test
    fun `a failed install offers retry`() {
        show(EXTENSIONS_STATE.copy(steps = mapOf(WEBTOONS.id to InstallStep.ERROR)))
        openDrawer()

        composeRule.onNodeWithText("Retry").performClick()

        assertEquals(listOf(ExtensionsEvent.Install(WEBTOONS)), events)
    }

    @Test
    fun `an installed row opens its source and one of the catalogue is installed`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("Bato.to").performClick()
        openDrawer()
        composeRule.onNodeWithText("Webtoons").performClick()

        assertEquals(listOf("Bato.to"), opened)
        assertEquals(listOf(ExtensionsEvent.Install(WEBTOONS)), events)
    }

    @Test
    fun `the filter menu picks a kind and shows NSFW`() {
        show(EXTENSIONS_STATE.copy(kind = KindFilter.MANGA))

        composeRule.onNodeWithTag(EXTENSIONS_FILTER_TAG).assert(hasStateDescription("Manga")).performClick()
        composeRule.onNodeWithText("Show 18+").assertIsOn().performClick()
        composeRule.onNodeWithText("Manga").assertIsSelected()
        composeRule.onNodeWithText("Novel").performClick()

        assertEquals(listOf(ExtensionsEvent.NsfwToggled, ExtensionsEvent.KindPicked(KindFilter.NOVEL)), events)
    }

    @Test
    fun `the menu of the header leads to the rest`() {
        show(EXTENSIONS_STATE)

        for (tag in listOf(EXTENSIONS_REFRESH_TAG, EXTENSIONS_MIGRATION_TAG, EXTENSIONS_SETTINGS_TAG)) {
            composeRule.onNodeWithTag(EXTENSIONS_MORE_TAG).performClick()
            composeRule.onNodeWithTag(tag).performClick()
        }

        assertEquals(listOf<ExtensionsEvent>(ExtensionsEvent.Refreshed), events)
        assertEquals(listOf("migration", "settings"), opened)
    }

    @Test
    fun `an extension that failed to load says so and offers its update, or to uninstall it`() {
        val outdated =
            extension("Broken", ExtensionState.HAS_UPDATE).copy(loadError = ExtensionLoadError.COULD_NOT_LOAD)
        val broken = extension("Bad", ExtensionState.INSTALLED).copy(loadError = ExtensionLoadError.NOT_SIGNED)

        show(
            EXTENSIONS_STATE.copy(
                groups = ExtensionGroups(installed = listOf(outdated, broken)),
            ),
        )

        composeRule.onNodeWithText("Could not load", useUnmergedTree = true).assertExists()
        composeRule.onNodeWithText("Not signed", useUnmergedTree = true).assertExists()
        composeRule.onNode(hasText("Update") and hasAnyAncestor(hasTestTag(EXTENSIONS_LIST_TAG))).performClick()
        composeRule.onNodeWithText("Uninstall").performClick()

        assertEquals(
            listOf(ExtensionsEvent.Install(outdated), ExtensionsEvent.UninstallClicked(broken)),
            events,
        )
    }

    @Test
    fun `the sort menu picks an order`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithContentDescription("Sort by").performClick()
        composeRule.onNodeWithText("Recently installed").performClick()

        assertEquals(listOf(ExtensionsEvent.OrderPicked(InstalledOrder.RECENTLY_INSTALLED)), events)
    }

    @Test
    fun `a message shows once and is marked shown`() {
        show(EXTENSIONS_STATE.copy(message = ExtensionsMessage.RepositoriesFailed(count = 2)))

        composeRule.onNodeWithText("2 repositories could not be read").assertIsDisplayed()
        assertTrue(ExtensionsEvent.MessageShown in events)
    }

    @Test
    fun `a running read lays its progress over the list without moving it`() {
        var state by mutableStateOf(EXTENSIONS_STATE.copy(isRefreshing = false))

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsContent(state = state, repos = ONE_REPO_STATE, onEvent = {}, onRepoEvent = {})
            }
        }

        val before = composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).getUnclippedBoundsInRoot()

        state = state.copy(isRefreshing = true)

        assertEquals(before, composeRule.onNodeWithTag(EXTENSIONS_LIST_TAG).getUnclippedBoundsInRoot())
    }

    @Test
    fun `the three dots and a long press open the details`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithContentDescription("Options of Bato.to").performClick()
        composeRule.onNodeWithText("Bato.to").performTouchInput { longClick() }

        assertEquals(List(2) { ExtensionsEvent.DetailsOpened(BATO) }, events)
    }

    @Test
    fun `a row without a source to open shows its details`() {
        show(EXTENSIONS_STATE)

        composeRule.onNodeWithText("Rogue Scans").performClick()

        assertEquals(listOf(ExtensionsEvent.DetailsOpened(ROGUE)), events)
        assertTrue(opened.isEmpty())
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
    fun `an empty list says so`() {
        show(ExtensionsUiState(isLoading = false))

        composeRule.onNodeWithText("No extensions found").assertIsDisplayed()
    }

    private fun openDrawer() {
        composeRule.onNodeWithTag(DRAWER_STRIP_TAG).performClick()
        composeRule.waitForIdle()
    }

    private fun show(state: ExtensionsUiState) {
        composeRule.setContent {
            TachiTheme(darkTheme = false, dynamicColor = false) {
                ExtensionsContent(
                    state = state,
                    repos = ONE_REPO_STATE,
                    onEvent = { events += it },
                    onRepoEvent = {},
                    onSourceClick = { source -> opened += source.name },
                    onSettingsClick = { opened += "settings" },
                    onWebsiteClick = { url, _, _ -> websites += url },
                    onMigrationClick = { opened += "migration" },
                    onMigrate = { works -> migrated = works },
                )
            }
        }
    }
}
