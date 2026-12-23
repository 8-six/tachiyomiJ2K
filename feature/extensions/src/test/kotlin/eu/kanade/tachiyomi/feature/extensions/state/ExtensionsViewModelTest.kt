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
class ExtensionsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val mangaDex = extension("MangaDex", ExtensionState.HAS_UPDATE, lang = "all")
    private val komga = extension("Komga", ExtensionState.HAS_UPDATE, lang = "all")
    private val bato = extension("Bato.to", ExtensionState.INSTALLED, lang = "all")
    private val rogue = extension("Rogue", ExtensionState.UNTRUSTED)
    private val webtoons = extension("Webtoons")
    private val catalog = FakeExtensionsCatalog(listOf(mangaDex, komga, bato, rogue, webtoons))
    private val store = FakePreferenceStore()
    private val preferences =
        Preferences(store = store, defaults = PreferenceDefaults(isDynamicColorAvailable = false)).apply {
            enabledLanguages().set(setOf("all", "en"))
            hasPromptedBeforeUpdateAll().set(true)
        }

    @Test
    fun `the catalog fills the sections`() =
        withViewModel { viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals(listOf("updates", "installed", "available:en"), state.sections.map { section -> section.key })
            assertFalse(state.isShowingKinds)
            assertEquals(1, catalog.refreshes)
            assertFalse(state.isRefreshing)
        }

    @Test
    fun `a novel plugin shows the kind chips and the kind filters the list`() =
        withViewModel { viewModel ->
            catalog.list.value = catalog.list.value + extension("Royal Road", kind = ExtensionKind.NOVEL)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isShowingKinds)

            viewModel.onEvent(ExtensionsEvent.KindPicked(KindFilter.NOVEL))
            advanceUntilIdle()

            assertEquals(KindFilter.NOVEL, viewModel.state.value.kind)
            val names =
                viewModel.state.value.sections
                    .flatMap { section -> section.items }
                    .map { item -> item.name }

            assertEquals(listOf("Royal Road"), names)
        }

    @Test
    fun `the query filters the list`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.QueryChanged("web"))
            advanceUntilIdle()

            assertEquals("web", viewModel.state.value.query)
            assertEquals(
                listOf(webtoons),
                viewModel.state.value.sections
                    .flatMap { it.items },
            )
        }

    @Test
    fun `picking an order saves it and resorts the installed group`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.OrderPicked(InstalledOrder.RECENTLY_INSTALLED))
            advanceUntilIdle()

            assertEquals(InstalledOrder.RECENTLY_INSTALLED.value, preferences.installedExtensionsOrder().get())
            val installed =
                viewModel.state.value.sections
                    .first { it is ExtensionSection.Installed }

            assertEquals(InstalledOrder.RECENTLY_INSTALLED, (installed as ExtensionSection.Installed).order)
        }

    @Test
    fun `an install that finishes clears its step`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.Install(webtoons))
            advanceUntilIdle()

            assertEquals(listOf(webtoons.id), catalog.installed)
            assertNull(viewModel.state.value.steps[webtoons.id])
        }

    @Test
    fun `an install still running is followed again, and only cancel stops it`() {
        catalog.running = setOf(webtoons.id)
        catalog.stuck = setOf(webtoons.id)

        withViewModel { viewModel ->
            assertEquals(InstallStep.DOWNLOADING, viewModel.state.value.steps[webtoons.id])
            assertTrue(catalog.stopped.isEmpty())

            viewModel.onEvent(ExtensionsEvent.CancelInstall(webtoons))
            advanceUntilIdle()

            assertEquals(listOf(webtoons.id), catalog.stopped)
            assertNull(viewModel.state.value.steps[webtoons.id])
        }
    }

    @Test
    fun `a failed install keeps its error and reports it`() =
        withViewModel { viewModel ->
            catalog.steps = listOf(InstallStep.DOWNLOADING, InstallStep.ERROR)
            viewModel.onEvent(ExtensionsEvent.Install(webtoons))
            advanceUntilIdle()

            assertEquals(InstallStep.ERROR, viewModel.state.value.steps[webtoons.id])
            assertEquals(ExtensionsMessage.InstallFailed("Webtoons"), viewModel.state.value.message)

            viewModel.onEvent(ExtensionsEvent.MessageShown)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `an install that throws ends in an error`() =
        withViewModel { viewModel ->
            catalog.isInstallThrowing = true
            viewModel.onEvent(ExtensionsEvent.Install(webtoons))
            advanceUntilIdle()

            assertEquals(InstallStep.ERROR, viewModel.state.value.steps[webtoons.id])
        }

    @Test
    fun `the first update all says some may prompt, once, and not with shizuku`() {
        preferences.hasPromptedBeforeUpdateAll().set(false)

        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isAskingUpdateAll)
            assertTrue(catalog.installed.isEmpty())

            viewModel.onEvent(ExtensionsEvent.UpdateAllDismissed)
            assertFalse(viewModel.state.value.isAskingUpdateAll)
            assertFalse(preferences.hasPromptedBeforeUpdateAll().get())

            preferences.extensionInstaller().set(1)
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
            advanceUntilIdle()
            assertFalse(viewModel.state.value.isAskingUpdateAll)
            assertEquals(setOf(mangaDex.id, komga.id), catalog.installed.toSet())

            preferences.extensionInstaller().set(0)
            viewModel.onEvent(ExtensionsEvent.UpdateAllConfirmed)
            advanceUntilIdle()
            assertTrue(preferences.hasPromptedBeforeUpdateAll().get())
        }
    }

    @Test
    fun `update all installs every pending update`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
            advanceUntilIdle()

            assertEquals(setOf(mangaDex.id, komga.id), catalog.installed.toSet())
        }

    @Test
    fun `cancelling one update stops it without an error and leaves the other`() =
        withViewModel { viewModel ->
            catalog.stuck = setOf(mangaDex.id, komga.id)
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
            advanceUntilIdle()
            assertTrue(viewModel.state.value.isUpdating)

            viewModel.onEvent(ExtensionsEvent.CancelInstall(mangaDex))
            advanceUntilIdle()

            assertEquals(listOf(mangaDex.id), catalog.cancelled)
            assertEquals(mapOf(komga.id to InstallStep.DOWNLOADING), viewModel.state.value.steps)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `cancelling the updates stops them all and a cancelled one can start again`() =
        withViewModel { viewModel ->
            catalog.stuck = setOf(mangaDex.id, komga.id)
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
            advanceUntilIdle()
            viewModel.onEvent(ExtensionsEvent.CancelUpdates)
            advanceUntilIdle()

            assertEquals(setOf(mangaDex.id, komga.id), catalog.cancelled.toSet())
            assertFalse(viewModel.state.value.isUpdating)

            catalog.stuck = emptySet()
            viewModel.onEvent(ExtensionsEvent.Install(mangaDex))
            advanceUntilIdle()

            assertEquals(2, catalog.installed.count { id -> id == mangaDex.id })
            assertEquals(emptyMap<String, InstallStep>(), viewModel.state.value.steps)
        }

    @Test
    fun `the private installer mode changes the install label`() =
        withViewModel { viewModel ->
            assertFalse(viewModel.state.value.isInstallingPrivately)

            preferences.extensionInstaller().set(2)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isInstallingPrivately)
        }

    @Test
    fun `trust reaches the catalog and a failure is reported`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.Trust(rogue))
            advanceUntilIdle()
            assertEquals(listOf(rogue.id), catalog.trusted)

            catalog.isTrustFailing = true
            viewModel.onEvent(ExtensionsEvent.Trust(rogue))
            advanceUntilIdle()
            assertEquals(ExtensionsMessage.TrustFailed("Rogue"), viewModel.state.value.message)
        }

    @Test
    fun `a long press asks to uninstall and confirming removes the extension`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            assertEquals(bato, viewModel.state.value.confirmingUninstall)

            viewModel.onEvent(ExtensionsEvent.UninstallConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(bato.id), catalog.uninstalled)
            assertNull(viewModel.state.value.confirmingUninstall)
        }

    @Test
    fun `dismissing the uninstall dialog keeps the extension`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            viewModel.onEvent(ExtensionsEvent.UninstallDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.confirmingUninstall)
            assertEquals(emptyList<String>(), catalog.uninstalled)
        }

    @Test
    fun `a failed uninstall shows a message`() =
        withViewModel { viewModel ->
            catalog.isUninstallFailing = true
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            viewModel.onEvent(ExtensionsEvent.UninstallConfirmed)
            advanceUntilIdle()

            assertEquals(ExtensionsMessage.UninstallFailed("Bato.to"), viewModel.state.value.message)
            assertNull(viewModel.state.value.confirmingUninstall)
        }

    @Test
    fun `the language dialog opens and closes`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.LanguagesClicked)
            assertTrue(viewModel.state.value.isPickingLanguages)

            viewModel.onEvent(ExtensionsEvent.LanguagesDismissed)
            assertFalse(viewModel.state.value.isPickingLanguages)
        }

    @Test
    fun `the language filter lists the languages and stores its choice in j2k's key`() =
        withViewModel { viewModel ->
            assertEquals(listOf("all", "en"), viewModel.state.value.availableLanguages)
            assertEquals(setOf("all", "en"), viewModel.state.value.enabledLanguages)

            viewModel.onEvent(ExtensionsEvent.LanguageToggled(language = "en", isEnabled = false))
            advanceUntilIdle()

            assertEquals(setOf("all"), preferences.enabledLanguages().get())
            assertEquals(setOf("all"), viewModel.state.value.enabledLanguages)
            assertFalse(
                viewModel.state.value.sections
                    .any { section -> section is ExtensionSection.Available },
            )
            assertEquals(setOf("all"), store.raw()[PreferenceKeys.ENABLED_LANGUAGES])
        }

    @Test
    fun `the language filter includes installed extensions and enabled languages`() =
        withViewModel { viewModel ->
            preferences.enabledLanguages().set(setOf("all"))
            catalog.list.value =
                listOf(
                    extension("MangaDex", state = ExtensionState.UNTRUSTED, lang = ""),
                    extension("Old Reader", state = ExtensionState.OBSOLETE, lang = "pt"),
                )
            advanceUntilIdle()

            assertEquals(listOf("all", "pt", "other"), viewModel.state.value.availableLanguages)
            assertEquals(setOf("all"), viewModel.state.value.enabledLanguages)
        }

    @Test
    fun `the language filter keeps enabled languages without any extension`() =
        withViewModel { viewModel ->
            preferences.enabledLanguages().set(setOf("en"))
            catalog.list.value = emptyList()
            advanceUntilIdle()

            assertEquals(listOf("en"), viewModel.state.value.availableLanguages)

            preferences.enabledLanguages().set(emptySet())
            advanceUntilIdle()

            assertEquals(emptyList<String>(), viewModel.state.value.availableLanguages)
        }

    @Test
    fun `a refresh reports the repositories that failed`() =
        withViewModel { viewModel ->
            catalog.failedRepositories = 2
            viewModel.onEvent(ExtensionsEvent.Refreshed)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isRefreshing)
            assertEquals(ExtensionsMessage.RepositoriesFailed(2), viewModel.state.value.message)
        }

    private fun withViewModel(block: suspend TestScope.(ExtensionsViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel = ExtensionsViewModel(catalog = catalog, preferences = preferences)

            advanceUntilIdle()
            block(viewModel)
        }
}
