package eu.kanade.tachiyomi.feature.extensions.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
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
    private val bato =
        extension(
            name = "Bato.to",
            state = ExtensionState.INSTALLED,
            lang = "all",
            sources = listOf(source(id = 11L, name = "Bato.to"), source(id = 12L, name = "Bato.to", lang = "es")),
        )
    private val rogue = extension("Rogue", ExtensionState.UNTRUSTED)
    private val webtoons = extension("Webtoons")
    private val catalog = FakeExtensionsCatalog(listOf(mangaDex, komga, bato, rogue, webtoons))
    private val missing = FakeMissingSources()
    private val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
            .apply {
                enabledLanguages().set(setOf("all", "en"))
                hasPromptedBeforeUpdateAll().set(true)
            }

    @Test
    fun `the catalog fills the groups, and the sources the library misses join them`() =
        withViewModel { viewModel ->
            assertEquals(listOf(komga, mangaDex), viewModel.state.value.groups.updates)
            assertEquals(1, catalog.refreshes)
            assertTrue(viewModel.state.value.isRead)

            missing.sources.value = listOf(missing("Maré Scans"))
            advanceUntilIdle()

            assertEquals(missing.sources.value, viewModel.state.value.groups.missing)
        }

    @Test
    fun `the kind and the query filter the list`() =
        withViewModel { viewModel ->
            val novel = extension("Royal Road", kind = ExtensionKind.NOVEL)

            catalog.list.value += novel
            viewModel.onEvent(ExtensionsEvent.KindPicked(KindFilter.NOVEL))
            advanceUntilIdle()
            assertEquals(listOf(novel), viewModel.listed())

            viewModel.onEvent(ExtensionsEvent.KindPicked(KindFilter.ALL))
            viewModel.onEvent(ExtensionsEvent.QueryChanged("web"))
            advanceUntilIdle()
            assertEquals(listOf(webtoons), viewModel.listed())
        }

    @Test
    fun `picking an order and showing NSFW are saved`() =
        withViewModel { viewModel ->
            val isShown = preferences.showNsfwSources().get()

            viewModel.onEvent(ExtensionsEvent.OrderPicked(InstalledOrder.RECENTLY_INSTALLED))
            viewModel.onEvent(ExtensionsEvent.NsfwToggled)
            advanceUntilIdle()

            assertEquals(InstalledOrder.RECENTLY_INSTALLED.value, preferences.installedExtensionsOrder().get())
            assertEquals(InstalledOrder.RECENTLY_INSTALLED, viewModel.state.value.order)
            assertEquals(!isShown, preferences.showNsfwSources().get())
            assertEquals(!isShown, viewModel.state.value.isShowingNsfw)
        }

    @Test
    fun `a fold is remembered and toggled back`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.GroupToggled("available:en"))
            advanceUntilIdle()
            assertEquals(setOf("available:en"), viewModel.state.value.toggledGroups)
            assertEquals(setOf("available:en"), preferences.toggledExtensionGroups().get())

            viewModel.onEvent(ExtensionsEvent.GroupToggled("available:en"))
            advanceUntilIdle()
            assertEquals(emptySet<String>(), viewModel.state.value.toggledGroups)
        }

    @Test
    fun `an install turns its language on, so its sources show, and an update does not`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.Install(extension("Rawkuma", lang = "ja")))
            viewModel.onEvent(ExtensionsEvent.Install(extension("Union", ExtensionState.HAS_UPDATE, lang = "pt")))
            advanceUntilIdle()

            assertEquals(setOf("all", "en", "ja"), preferences.enabledLanguages().get())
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
            assertEquals(
                InstallProgress(name = "Komga", isUpdate = true, position = 1, total = 2),
                viewModel.state.value.installing,
            )

            viewModel.onEvent(ExtensionsEvent.CancelInstall(mangaDex))
            advanceUntilIdle()

            assertEquals(
                1,
                viewModel.state.value.installing
                    ?.total,
            )

            assertEquals(listOf(mangaDex.id), catalog.cancelled)
            assertEquals(mapOf(komga.id to InstallStep.DOWNLOADING), viewModel.state.value.steps)
            assertNull(viewModel.state.value.message)
        }

    @Test
    fun `cancelling the installs stops them all and a cancelled one can start again`() =
        withViewModel { viewModel ->
            catalog.stuck = setOf(mangaDex.id, komga.id)
            viewModel.onEvent(ExtensionsEvent.UpdateAll)
            advanceUntilIdle()
            viewModel.onEvent(ExtensionsEvent.CancelInstalls)
            advanceUntilIdle()

            assertEquals(setOf(mangaDex.id, komga.id), catalog.cancelled.toSet())
            assertNull(viewModel.state.value.installing)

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
    fun `an extension with works asks to uninstall and confirming removes it`() =
        withViewModel { viewModel ->
            keepWorks()
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            assertEquals(bato, viewModel.state.value.confirmingUninstall)

            viewModel.onEvent(ExtensionsEvent.UninstallConfirmed)
            advanceUntilIdle()

            assertEquals(listOf(bato.id), catalog.uninstalled)
            assertNull(viewModel.state.value.confirmingUninstall)
        }

    @Test
    fun `an extension without works goes at once, and one that did not load asks`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            advanceUntilIdle()

            assertEquals(listOf(bato.id), catalog.uninstalled)
            assertNull(viewModel.state.value.confirmingUninstall)

            viewModel.onEvent(ExtensionsEvent.UninstallClicked(rogue))
            assertEquals(rogue, viewModel.state.value.confirmingUninstall)
        }

    @Test
    fun `the details stay open while the extension is on the device`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.DetailsOpened(mangaDex))
            catalog.list.value =
                catalog.list.value.map { extension ->
                    if (extension == mangaDex) mangaDex.copy(state = ExtensionState.INSTALLED) else extension
                }

            advanceUntilIdle()
            assertEquals(mangaDex.copy(state = ExtensionState.INSTALLED), viewModel.state.value.opened)

            catalog.list.value = listOf(bato)
            advanceUntilIdle()
            assertNull(viewModel.state.value.opened)

            // Installed again later, it does not open by itself.
            catalog.list.value = listOf(bato, mangaDex)
            advanceUntilIdle()
            assertNull(viewModel.state.value.opened)
        }

    @Test
    fun `hiding a source, pinning and incognito are saved where the rest of the app reads them`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ExtensionsEvent.SourcesShown(sources = bato.sources.takeLast(1), isShown = false))
            viewModel.onEvent(ExtensionsEvent.PinToggled(extension = bato, isPinned = true))
            viewModel.onEvent(ExtensionsEvent.IncognitoToggled(extension = bato, isIncognito = true))
            advanceUntilIdle()

            assertEquals(setOf("12"), preferences.hiddenSources().get())
            assertEquals(setOf("11"), preferences.pinnedCatalogues().get())
            assertEquals(setOf(bato.id), preferences.incognitoExtensions().get())

            val state = viewModel.state.value

            assertTrue(state.choices.isPinned(bato) && state.choices.isIncognito(bato))
            assertEquals(bato, state.groups.installed.first())
        }

    @Test
    fun `unpinning removes every source of the extension, and all of them show again together`() =
        withViewModel { viewModel ->
            preferences.pinnedCatalogues().set(setOf("11", "12", "99"))
            preferences.hiddenSources().set(setOf("11", "12", "99"))

            viewModel.onEvent(ExtensionsEvent.PinToggled(extension = bato, isPinned = false))
            viewModel.onEvent(ExtensionsEvent.SourcesShown(sources = bato.sources, isShown = true))
            advanceUntilIdle()

            assertEquals(setOf("99"), preferences.pinnedCatalogues().get())
            assertEquals(setOf("99"), preferences.hiddenSources().get())
        }

    @Test
    fun `dismissing the uninstall dialog keeps the extension`() =
        withViewModel { viewModel ->
            keepWorks()
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            viewModel.onEvent(ExtensionsEvent.UninstallDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.confirmingUninstall)
            assertEquals(emptyList<String>(), catalog.uninstalled)
        }

    @Test
    fun `a failed uninstall shows a message`() =
        withViewModel { viewModel ->
            keepWorks()
            catalog.isUninstallFailing = true
            viewModel.onEvent(ExtensionsEvent.UninstallClicked(bato))
            viewModel.onEvent(ExtensionsEvent.UninstallConfirmed)
            advanceUntilIdle()

            assertEquals(ExtensionsMessage.UninstallFailed("Bato.to"), viewModel.state.value.message)
            assertNull(viewModel.state.value.confirmingUninstall)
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

    private fun TestScope.keepWorks() {
        missing.works.value = mapOf(11L to 2)
        advanceUntilIdle()
    }

    private fun ExtensionsViewModel.listed(): List<ExtensionInfo> =
        state.value.groups.run { untrusted + installed + available.flatMap { language -> language.items } }

    private fun withViewModel(block: suspend TestScope.(ExtensionsViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel = ExtensionsViewModel(catalog = catalog, missing = missing, preferences = preferences)

            advanceUntilIdle()
            block(viewModel)
        }
}
