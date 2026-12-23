package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.ui.test.junit4.v2.createComposeRule
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionState
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsViewModel
import eu.kanade.tachiyomi.feature.extensions.state.FakeExtensionsCatalog
import eu.kanade.tachiyomi.feature.extensions.state.FakePreferenceStore
import eu.kanade.tachiyomi.feature.extensions.state.extension
import kotlinx.coroutines.CompletableDeferred
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ExtensionsUpdateAllLinkTest {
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

        val viewModel = ExtensionsViewModel(catalog = catalog, preferences = preferences)

        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                ExtensionsScreen(
                    viewModel = viewModel,
                    onBack = {},
                    onExtensionClick = {},
                    onReposClick = {},
                    isUpdateAllRequested = true,
                )
            }
        }

        composeRule.waitForIdle()
        assertTrue(catalog.installed.isEmpty())

        catalog.list.value = catalog.list.value + outdated
        gate.complete(Unit)
        composeRule.waitForIdle()

        assertEquals(listOf(outdated.id), catalog.installed)
    }
}
