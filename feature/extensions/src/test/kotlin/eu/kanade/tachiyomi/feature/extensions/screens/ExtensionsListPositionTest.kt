package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.extensions.components.EXTENSION_GROUP_TAG
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionGroups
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

    private val available =
        (1..40).map { number -> extension("Source $number", ExtensionState.AVAILABLE, lang = "en") }
    private val outdated = extension("Komga", ExtensionState.HAS_UPDATE, lang = "all")
    private val catalog = FakeExtensionsCatalog(available)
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
    fun `an update found while the list is at its top is in sight`() {
        showScreen()

        catalog.list.value = available + outdated
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(EXTENSION_GROUP_TAG + ExtensionGroups.PENDING).assertIsDisplayed()
    }

    @Test
    fun `leaving a search shows the pending group again`() {
        catalog.list.value = available + outdated
        showScreen()

        viewModel.onEvent(ExtensionsEvent.QueryChanged("Source"))
        composeRule.waitForIdle()
        viewModel.onEvent(ExtensionsEvent.QueryChanged(""))
        composeRule.waitForIdle()

        composeRule.onNodeWithTag(EXTENSION_GROUP_TAG + ExtensionGroups.PENDING).assertIsDisplayed()
    }

    private fun showScreen() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsScreen(
                    viewModel = viewModel,
                    reposViewModel = ReposViewModel(FakeReposCatalog(emptyList()), catalog),
                    onExtensionClick = {},
                    onSettingsClick = {},
                    onWebsiteClick = { _, _ -> },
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
