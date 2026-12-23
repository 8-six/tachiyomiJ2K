package eu.kanade.tachiyomi.feature.extensions.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.PreferenceKeys
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class ExtensionDetailsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val mangaDex = extension("MangaDex", ExtensionState.HAS_UPDATE, lang = "all")
    private val details =
        FakeExtensionDetailsCatalog(
            details(
                info = mangaDex,
                sources =
                    listOf(
                        source(id = 1L, name = "MangaDex", baseUrl = "https://mangadex.org"),
                        source(id = 2L, name = "MangaDex", baseUrl = "https://mangadex.org"),
                        source(id = 3L, name = "MangaDex"),
                    ),
                repoUrl = "https://github.com/keiyoushi/extensions",
            ),
        )
    private val catalog = FakeExtensionsCatalog(listOf(mangaDex))
    private val store = FakePreferenceStore()
    private val preferences = Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false))

    @Test
    fun `the details of the extension load`() =
        withViewModel { viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals("MangaDex", state.details?.run { info.name })
            assertFalse(state.isGone)
        }

    @Test
    fun `uninstall asks first and the screen closes once the extension is gone`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionDetailsEvent.UninstallClicked)
            assertTrue(viewModel.state.value.isConfirmingUninstall)
            assertEquals(emptyList<String>(), details.uninstalled)

            viewModel.onEvent(ExtensionDetailsEvent.UninstallConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(mangaDex.id), details.uninstalled)
            assertFalse(viewModel.state.value.isConfirmingUninstall)
            assertTrue(viewModel.state.value.isGone)
        }

    @Test
    fun `dismissing the dialog keeps the extension`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionDetailsEvent.UninstallClicked)
            viewModel.onEvent(ExtensionDetailsEvent.UninstallDismissed)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isConfirmingUninstall)
            assertEquals(emptyList<String>(), details.uninstalled)
        }

    @Test
    fun `a failed uninstall shows a message and keeps the screen`() =
        withViewModel { viewModel ->
            details.isUninstallFailing = true
            viewModel.onEvent(ExtensionDetailsEvent.UninstallConfirmed)
            advanceUntilIdle()

            assertEquals(ExtensionsMessage.UninstallFailed("MangaDex"), viewModel.state.value.message)
            assertFalse(viewModel.state.value.isGone)

            viewModel.onEvent(ExtensionDetailsEvent.MessageShown)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `an extension removed elsewhere closes the screen`() =
        withViewModel { viewModel ->
            details.current.value = null
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isGone)
        }

    @Test
    fun `update runs the install and clears its step at the end`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionDetailsEvent.UpdateClicked)
            advanceUntilIdle()

            assertEquals(listOf(mangaDex.id), catalog.installed)
            assertNull(viewModel.state.value.step)
        }

    @Test
    fun `cancelling a running update clears its step without an error`() =
        withViewModel { viewModel ->
            catalog.stuck = setOf(mangaDex.id)
            viewModel.onEvent(ExtensionDetailsEvent.UpdateClicked)
            advanceUntilIdle()
            viewModel.onEvent(ExtensionDetailsEvent.UpdateCancelled)
            advanceUntilIdle()

            assertEquals(listOf(mangaDex.id), catalog.cancelled)
            assertNull(viewModel.state.value.step)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `a failed update keeps the error step and shows a message`() =
        withViewModel { viewModel ->
            catalog.steps = listOf(InstallStep.DOWNLOADING, InstallStep.ERROR)
            viewModel.onEvent(ExtensionDetailsEvent.UpdateClicked)
            advanceUntilIdle()

            assertEquals(InstallStep.ERROR, viewModel.state.value.step)
            assertEquals(ExtensionsMessage.InstallFailed("MangaDex"), viewModel.state.value.message)
        }

    @Test
    fun `trust, app info and the source switch reach the catalogs`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionDetailsEvent.TrustClicked)
            viewModel.onEvent(ExtensionDetailsEvent.AppInfoClicked)
            viewModel.onEvent(ExtensionDetailsEvent.SourceToggled(sourceId = 1L, isEnabled = false))
            advanceUntilIdle()

            assertEquals(listOf(mangaDex.id), catalog.trusted)
            assertEquals(listOf(mangaDex.id), details.appInfos)
            assertEquals(listOf(1L to false), details.toggles)
        }

    @Test
    fun `a failed trust shows a message`() =
        withViewModel { viewModel ->
            catalog.isTrustFailing = true
            viewModel.onEvent(ExtensionDetailsEvent.TrustClicked)
            advanceUntilIdle()

            assertEquals(ExtensionsMessage.TrustFailed("MangaDex"), viewModel.state.value.message)
        }

    @Test
    fun `enable all and disable all reach every source of the extension`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionDetailsEvent.EnableAllClicked)
            viewModel.onEvent(ExtensionDetailsEvent.DisableAllClicked)
            advanceUntilIdle()

            assertEquals(
                listOf(listOf(1L, 2L, 3L) to true, listOf(1L, 2L, 3L) to false),
                details.bulkToggles,
            )
        }

    @Test
    fun `clear cookies sends the distinct source addresses and reports the count`() =
        withViewModel { viewModel ->
            details.cookieCount = 4
            viewModel.onEvent(ExtensionDetailsEvent.ClearCookiesClicked)
            advanceUntilIdle()

            assertEquals(listOf(listOf("https://mangadex.org")), details.clearedUrls)
            assertEquals(ExtensionsMessage.CookiesCleared(4), viewModel.state.value.message)

            viewModel.onEvent(ExtensionDetailsEvent.MessageShown)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `a failed cookie clear shows a message`() =
        withViewModel { viewModel ->
            details.isClearCookiesFailing = true
            viewModel.onEvent(ExtensionDetailsEvent.ClearCookiesClicked)
            advanceUntilIdle()

            assertEquals(ExtensionsMessage.CookiesClearFailed, viewModel.state.value.message)
        }

    @Test
    fun `open repo opens the extension's repository`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionDetailsEvent.OpenRepoClicked)
            advanceUntilIdle()

            assertEquals(listOf("https://github.com/keiyoushi/extensions"), details.openedUrls)
        }

    @Test
    fun `the incognito switch adds and removes only this package in j2k's key`() =
        withViewModel { viewModel ->
            preferences.incognitoExtensions().set(setOf("other.pkg"))
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isIncognito)

            viewModel.onEvent(ExtensionDetailsEvent.IncognitoToggled(isEnabled = true))
            advanceUntilIdle()

            assertEquals(setOf("other.pkg", mangaDex.id), store.raw()[PreferenceKeys.INCOGNITO_EXTENSIONS])
            assertTrue(viewModel.state.value.isIncognito)

            viewModel.onEvent(ExtensionDetailsEvent.IncognitoToggled(isEnabled = false))
            advanceUntilIdle()

            assertEquals(setOf("other.pkg"), preferences.incognitoExtensions().get())
            assertFalse(viewModel.state.value.isIncognito)
        }

    @Test
    fun `the switch follows a change made elsewhere`() =
        withViewModel { viewModel ->
            preferences.incognitoExtensions().set(setOf(mangaDex.id))
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isIncognito)
        }

    private fun withViewModel(block: suspend TestScope.(ExtensionDetailsViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel =
                ExtensionDetailsViewModel(
                    id = mangaDex.id,
                    details = details,
                    catalog = catalog,
                    preferences = preferences,
                )

            advanceUntilIdle()
            block(viewModel)
        }
}
