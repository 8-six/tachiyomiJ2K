package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsEvent
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import eu.kanade.tachiyomi.feature.extensions.state.FakeExtensionsCatalog
import eu.kanade.tachiyomi.feature.extensions.state.FakeMissingSources
import eu.kanade.tachiyomi.feature.extensions.state.FakePreferenceStore
import eu.kanade.tachiyomi.feature.extensions.state.FakeReposCatalog
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel
import eu.kanade.tachiyomi.feature.extensions.state.extension
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtensionsListPositionTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val installed =
        (1..40).map { number -> extension("Source $number", ExtensionState.INSTALLED, lang = "en") }
    private val rogue = extension("Rogue Scans", ExtensionState.UNTRUSTED, lang = "all")
    private val catalog = FakeExtensionsCatalog(installed)
    private val viewModel =
        ExtensionsViewModel(
            catalog = catalog,
            missing = FakeMissingSources(),
            preferences =
                Preferences(
                    store = FakePreferenceStore(),
                    defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                ),
        )

    @Test
    fun `one to trust found while the list is at its top is in sight`() {
        showScreen()

        catalog.list.value = installed + rogue
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Pending").assertIsDisplayed()
    }

    @Test
    fun `leaving a search shows the pending group again`() {
        catalog.list.value = installed + rogue
        showScreen()

        viewModel.onEvent(ExtensionsEvent.QueryChanged("Source"))
        composeRule.waitForIdle()
        viewModel.onEvent(ExtensionsEvent.QueryChanged(""))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Pending").assertIsDisplayed()
    }

    private fun showScreen() {
        val reposViewModel = ReposViewModel(FakeReposCatalog(emptyList()), catalog)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsScreen(
                    viewModel = viewModel,
                    reposViewModel = reposViewModel,
                    onSourceClick = {},
                    onSourceSettingsClick = {},
                    onSettingsClick = {},
                    onWebsiteClick = { _, _, _ -> },
                    onMigrationClick = {},
                    onMigrate = {},
                    isUpdateAllRequested = false,
                    onUpdateAllHandle = {},
                )
            }
        }

        composeRule.waitForIdle()
    }
}
