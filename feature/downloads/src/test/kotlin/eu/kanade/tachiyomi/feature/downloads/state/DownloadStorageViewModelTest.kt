package eu.kanade.tachiyomi.feature.downloads.state

import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadStorageViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val onePiece =
        DownloadFolderSize(id = "MangaDex/One Piece", sourceName = "MangaDex", workName = "One Piece", bytes = 300)
    private val naruto = DownloadFolderSize(id = "Bato/Naruto", sourceName = "Bato", workName = "Naruto", bytes = 100)
    private val storage = FakeDownloadsStorage(folders = listOf(onePiece, naruto))

    @Test
    fun `opening scans the folder and reads the chosen folder`() =
        withViewModel { viewModel ->
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals(listOf(onePiece, naruto), state.folders)
            assertEquals(DownloadsFolder(), state.folder)
            assertEquals(1, storage.scans)
        }

    @Test
    fun `confirming deletes the selected folders and scans again`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadStorageEvent.FolderToggled(naruto.id))
            viewModel.onEvent(DownloadStorageEvent.DeleteClicked)
            viewModel.onEvent(DownloadStorageEvent.DeleteConfirmed)
            advanceUntilIdle()

            val state = viewModel.state.value

            assertEquals(listOf(setOf(naruto.id)), storage.deleted)
            assertEquals(listOf(onePiece), state.folders)
            assertTrue(state.selected.isEmpty())
            assertFalse(state.isDeleting)
            assertEquals(DownloadStorageNotice.DELETED, state.notice)
            assertEquals(2, storage.scans)
        }

    @Test
    fun `dismissing the dialog deletes nothing`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadStorageEvent.FolderToggled(naruto.id))
            viewModel.onEvent(DownloadStorageEvent.DeleteClicked)
            viewModel.onEvent(DownloadStorageEvent.DeleteDismissed)
            advanceUntilIdle()

            assertTrue(storage.deleted.isEmpty())
            assertEquals(setOf(naruto.id), viewModel.state.value.selected)
        }

    @Test
    fun `a failed delete shows its notice`() =
        withViewModel { viewModel ->
            storage.deleteFailure = IOException("read-only")
            viewModel.onEvent(DownloadStorageEvent.FolderToggled(naruto.id))
            viewModel.onEvent(DownloadStorageEvent.DeleteConfirmed)
            advanceUntilIdle()

            assertEquals(DownloadStorageNotice.DELETE_FAILED, viewModel.state.value.notice)
        }

    @Test
    fun `a picked folder is stored and flags the restart`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadStorageEvent.FolderPicked(TREE))
            advanceUntilIdle()

            assertEquals(listOf(TREE), storage.picked)
            assertEquals(DownloadsFolder(path = TREE, isRestartNeeded = true), viewModel.state.value.folder)
        }

    @Test
    fun `backing out of the picker changes nothing`() =
        withViewModel { viewModel ->
            viewModel.onEvent(DownloadStorageEvent.FolderPicked(null))
            advanceUntilIdle()

            assertTrue(storage.picked.isEmpty())
        }

    @Test
    fun `a refused folder shows its notice`() =
        withViewModel { viewModel ->
            storage.isFolderAccepted = false
            viewModel.onEvent(DownloadStorageEvent.FolderPicked(TREE))
            advanceUntilIdle()

            assertEquals(DownloadStorageNotice.FOLDER_REFUSED, viewModel.state.value.notice)
        }

    @Test
    fun `a failed scan ends loading with its notice and refresh scans again`() =
        runTest(main.testDispatcher) {
            storage.usageFailure = IOException("gone")
            val viewModel = DownloadStorageViewModel(storage)

            advanceUntilIdle()

            assertFalse(viewModel.state.value.isLoading)
            assertEquals(DownloadStorageNotice.LOAD_FAILED, viewModel.state.value.notice)

            storage.usageFailure = null
            viewModel.onEvent(DownloadStorageEvent.Refreshed)
            advanceUntilIdle()

            assertEquals(2, viewModel.state.value.folders.size)
        }

    @Test
    fun `a folder that does not answer is said to be missing, not empty, until it is back`() =
        withViewModel { viewModel ->
            storage.isFolderReachable = false
            viewModel.onEvent(DownloadStorageEvent.Refreshed)
            advanceUntilIdle()

            assertTrue(viewModel.state.value.isFolderMissing)
            assertTrue(
                viewModel.state.value.folders
                    .isEmpty(),
            )

            storage.isFolderReachable = true
            viewModel.onEvent(DownloadStorageEvent.Refreshed)
            advanceUntilIdle()

            assertFalse(viewModel.state.value.isFolderMissing)
            assertEquals(2, viewModel.state.value.folders.size)
        }

    private fun withViewModel(block: suspend TestScope.(DownloadStorageViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            val viewModel = DownloadStorageViewModel(storage)

            advanceUntilIdle()
            block(viewModel)
        }

    private companion object {
        const val TREE = "content://com.android.externalstorage.documents/tree/primary%3ATachi"
    }
}
