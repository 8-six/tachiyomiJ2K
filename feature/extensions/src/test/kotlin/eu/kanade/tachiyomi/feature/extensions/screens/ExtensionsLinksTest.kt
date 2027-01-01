package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import eu.kanade.tachiyomi.feature.extensions.state.FakeExtensionsCatalog
import eu.kanade.tachiyomi.feature.extensions.state.FakeMissingSources
import eu.kanade.tachiyomi.feature.extensions.state.FakePreferenceStore
import eu.kanade.tachiyomi.feature.extensions.state.FakeReposCatalog
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel
import eu.kanade.tachiyomi.feature.extensions.state.extension
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtensionsLinksTest {
    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `the update all link waits until the repositories were read`() {
        val outdated = extension("Komga", ExtensionState.HAS_UPDATE, lang = "all")
        val catalog = FakeExtensionsCatalog(listOf(extension("Bato", ExtensionState.INSTALLED, lang = "all")))
        val gate = CompletableDeferred<Unit>()
        val preferences =
            Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))

        preferences.hasPromptedBeforeUpdateAll().set(true)
        catalog.refreshGate = gate

        val viewModel =
            ExtensionsViewModel(catalog = catalog, missing = FakeMissingSources(), preferences = preferences)

        show(viewModel = viewModel, catalog = catalog, isUpdateAllRequested = true)

        composeRule.waitForIdle()
        assertTrue(catalog.installed.isEmpty())

        catalog.list.value = catalog.list.value + outdated
        gate.complete(Unit)
        composeRule.waitForIdle()

        assertEquals(listOf(outdated.id), catalog.installed)
    }

    @Test
    fun `a repository link opens the dialog with the address filled in, once`() {
        val catalog = FakeExtensionsCatalog(emptyList())
        val viewModel =
            ExtensionsViewModel(
                catalog = catalog,
                missing = FakeMissingSources(),
                preferences =
                    Preferences(
                        store = FakePreferenceStore(),
                        defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                    ),
            )

        show(viewModel = viewModel, catalog = catalog, addRepoUrl = "https://example.org/index.min.json")

        composeRule.onNodeWithText("https://example.org/index.min.json").assertIsDisplayed()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithText("https://example.org/index.min.json").assertDoesNotExist()
    }

    private fun show(
        viewModel: ExtensionsViewModel,
        catalog: FakeExtensionsCatalog,
        isUpdateAllRequested: Boolean = false,
        addRepoUrl: String? = null,
    ) {
        val reposViewModel = ReposViewModel(FakeReposCatalog(emptyList()), catalog)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                var isAsked by remember { mutableStateOf(isUpdateAllRequested) }
                var url by remember { mutableStateOf(addRepoUrl) }

                ExtensionsScreen(
                    viewModel = viewModel,
                    reposViewModel = reposViewModel,
                    onSourceClick = {},
                    onSourceSettingsClick = {},
                    onSettingsClick = {},
                    onWebsiteClick = { _, _, _ -> },
                    onMigrationClick = {},
                    onMigrate = {},
                    isUpdateAllRequested = isAsked,
                    onUpdateAllHandle = { isAsked = false },
                    addRepoUrl = url,
                    onAddRepoHandle = { url = null },
                )
            }
        }

        composeRule.waitForIdle()
    }
}
