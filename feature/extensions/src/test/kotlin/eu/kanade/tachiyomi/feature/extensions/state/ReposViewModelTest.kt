package eu.kanade.tachiyomi.feature.extensions.state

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
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ReposViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val keiyoushi =
        RepoInfo(url = KEIYOUSHI, kind = RepoKind.EXTENSION, name = "Keiyoushi", check = RepoCheck.Read(count = 1200))
    private val lnreader = RepoInfo(url = LNREADER, kind = RepoKind.PLUGIN)
    private val repos = FakeReposCatalog(listOf(lnreader, keiyoushi))
    private val catalog = FakeExtensionsCatalog(emptyList())

    private val ReposViewModel.error: RepoError?
        get() = state.value.editor?.error

    @Test
    fun `the repositories load sorted by URL and grouped by kind`() =
        withViewModel { viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals(
                mapOf(RepoKind.EXTENSION to listOf(keiyoushi), RepoKind.PLUGIN to listOf(lnreader)),
                state.groups,
            )
        }

    @Test
    fun `a readable URL is added and the extension list is read again`() =
        withViewModel { viewModel ->
            repos.readable += OTHER

            save(viewModel, " $OTHER ")

            assertNull(viewModel.state.value.editor)
            assertTrue(
                viewModel
                    .shown()
                    .any { repo -> repo.url == OTHER },
            )
            assertEquals(1, catalog.refreshes)
        }

    @Test
    fun `a blank, an invalid and a listed URL are refused before the network`() =
        withViewModel { viewModel ->
            save(viewModel, " ")
            assertEquals(RepoError.BLANK, viewModel.error)

            save(viewModel, "http://example.org/index.min.json")
            assertEquals(RepoError.INVALID, viewModel.error)

            save(viewModel, KEIYOUSHI.uppercase().replace(oldValue = "HTTPS://", newValue = "https://"))
            assertEquals(RepoError.DUPLICATE, viewModel.error)

            assertEquals(emptyList<String>(), repos.validated)
            assertEquals(0, catalog.refreshes)
        }

    @Test
    fun `an unreadable URL stays in the dialog with its error`() =
        withViewModel { viewModel ->
            save(viewModel, OTHER)

            val editor = viewModel.state.value.editor

            assertEquals(RepoError.UNREACHABLE, editor?.error)
            assertFalse(editor?.isSaving ?: true)
            assertEquals(listOf(OTHER), repos.validated)
            assertFalse(
                viewModel.state.value.repos
                    .any { repo -> repo.url == OTHER },
            )

            viewModel.onEvent(ReposEvent.TextChanged("https://"))
            assertNull(
                viewModel.state.value.editor
                    ?.error,
            )
        }

    @Test
    fun `a pointer to a listed index is a duplicate`() =
        withViewModel { viewModel ->
            repos.readable += OTHER
            repos.pointers[OTHER] = KEIYOUSHI

            save(viewModel, OTHER)

            assertEquals(RepoError.DUPLICATE, viewModel.error)
            assertEquals(1, viewModel.shown().size)
        }

    @Test
    fun `an edit replaces the URL and an unchanged one closes the dialog`() =
        withViewModel { viewModel ->
            repos.readable += OTHER

            viewModel.onEvent(ReposEvent.EditClicked(keiyoushi))
            assertEquals(
                KEIYOUSHI,
                viewModel.state.value.editor
                    ?.text,
            )
            viewModel.onEvent(ReposEvent.EditSaved)
            assertNull(viewModel.state.value.editor)

            viewModel.onEvent(ReposEvent.EditClicked(keiyoushi))
            viewModel.onEvent(ReposEvent.TextChanged(OTHER))
            viewModel.onEvent(ReposEvent.EditSaved)
            advanceUntilIdle()

            assertEquals(
                listOf(OTHER),
                viewModel
                    .shown()
                    .map { repo -> repo.url },
            )
            assertEquals(1, catalog.refreshes)
        }

    @Test
    fun `a removal asks first, then offers undo`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ReposEvent.RemoveClicked(keiyoushi))

            assertEquals(keiyoushi, viewModel.state.value.removing)

            viewModel.onEvent(ReposEvent.RemoveConfirmed)
            advanceUntilIdle()

            assertTrue(
                viewModel
                    .shown()
                    .isEmpty(),
            )
            assertEquals(ReposMessage.Removed(keiyoushi), viewModel.state.value.message)

            viewModel.onEvent(ReposEvent.MessageShown)
            viewModel.onEvent(ReposEvent.RemoveUndone(keiyoushi))
            advanceUntilIdle()

            assertEquals(
                listOf(KEIYOUSHI),
                viewModel
                    .shown()
                    .map { repo -> repo.url },
            )
            assertEquals(2, catalog.refreshes)
        }

    @Test
    fun `dismissing the removal keeps the repository`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ReposEvent.RemoveClicked(keiyoushi))
            viewModel.onEvent(ReposEvent.RemoveDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.removing)
            assertEquals(listOf(keiyoushi), viewModel.shown())
        }

    @Test
    fun `the switch turns an extension repository off and on`() =
        withViewModel { viewModel ->
            viewModel.onEvent(ReposEvent.EnabledToggled(keiyoushi))
            advanceUntilIdle()

            val disabled =
                viewModel
                    .shown()
                    .single()

            assertFalse(disabled.isEnabled)

            viewModel.onEvent(ReposEvent.EnabledToggled(disabled))
            advanceUntilIdle()

            assertTrue(
                viewModel
                    .shown()
                    .single()
                    .isEnabled,
            )
            assertTrue(catalog.refreshes >= 1)
        }

    @Test
    fun `a plugin repository is added to its group, which has no switch`() =
        withViewModel { viewModel ->
            repos.readable += OTHER
            viewModel.onEvent(ReposEvent.AddClicked())
            viewModel.onEvent(ReposEvent.KindPicked(RepoKind.PLUGIN))

            save(viewModel, OTHER)

            val shown = viewModel.shown(RepoKind.PLUGIN)

            assertEquals(listOf(OTHER, LNREADER), shown.map { repo -> repo.url })
            assertTrue(shown.all { repo -> repo.kind == RepoKind.PLUGIN && !repo.isSwitchable })

            viewModel.onEvent(ReposEvent.EnabledToggled(shown.first()))
            advanceUntilIdle()
            assertTrue(
                viewModel
                    .shown(RepoKind.PLUGIN)
                    .all { repo -> repo.isEnabled },
            )
        }

    @Test
    fun `the same URL may be an extension and a plugin repository`() =
        withViewModel { viewModel ->
            repos.readable += KEIYOUSHI
            viewModel.onEvent(ReposEvent.AddClicked())
            viewModel.onEvent(ReposEvent.KindPicked(RepoKind.PLUGIN))

            save(viewModel, KEIYOUSHI)

            assertNull(viewModel.state.value.editor)
        }

    @Test
    fun `a list that fails to load shows the error and loads again on retry`() =
        runTest(main.testDispatcher) {
            repos.loadFailure = IOException("broken preferences")
            val viewModel = ReposViewModel(repos = repos, catalog = catalog)

            advanceUntilIdle()

            assertTrue(viewModel.state.value.isFailed)

            repos.loadFailure = null
            viewModel.onEvent(ReposEvent.Retried)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isFailed)
            assertEquals(listOf(keiyoushi), viewModel.shown())
        }

    private fun ReposViewModel.shown(kind: RepoKind = RepoKind.EXTENSION): List<RepoInfo> =
        state.value.groups[kind].orEmpty()

    private fun TestScope.save(
        viewModel: ReposViewModel,
        url: String,
    ) {
        if (viewModel.state.value.editor == null) viewModel.onEvent(ReposEvent.AddClicked())
        viewModel.onEvent(ReposEvent.TextChanged(url))
        viewModel.onEvent(ReposEvent.EditSaved)
        advanceUntilIdle()
    }

    private fun withViewModel(block: suspend TestScope.(ReposViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel = ReposViewModel(repos = repos, catalog = catalog)

            advanceUntilIdle()
            block(viewModel)
        }

    private companion object {
        const val KEIYOUSHI = "https://github.com/keiyoushi/extensions/raw/repo/repo.json"
        const val LNREADER = "https://lnreader.example/plugins.min.json"
        const val OTHER = "https://example.org/index.min.json"
    }
}
