package eu.kanade.tachiyomi.feature.browse.state

import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.browse.local.LocalFolderStatus
import eu.kanade.tachiyomi.domain.browse.local.SafTreeLabel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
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
class LocalFoldersViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `nothing stored shows no folders`() =
        withViewModel { _, _, viewModel ->
            assertFalse(viewModel.state.value.isLoading)
            assertTrue(
                viewModel.state.value.folders
                    .isEmpty(),
            )
        }

    @Test
    fun `a picked folder keeps its grant and is stored in order`() =
        withViewModel { preferences, access, viewModel ->
            viewModel.onEvent(LocalFoldersEvent.FolderPicked(MANGA))
            viewModel.onEvent(LocalFoldersEvent.FolderPicked(BOOKS))
            advanceUntilIdle()

            assertEquals("$MANGA\n$BOOKS", preferences.localSourceFolders().get())
            assertEquals(setOf(MANGA, BOOKS), access.granted)
            assertEquals(
                listOf(
                    LocalFolderRow(
                        uri = MANGA,
                        label = SafTreeLabel(volumeId = "primary", path = "Manga"),
                        status = LocalFolderStatus.OK,
                    ),
                    LocalFolderRow(
                        uri = BOOKS,
                        label = SafTreeLabel(volumeId = "1A2B-3C4D", path = "Books"),
                        status = LocalFolderStatus.OK,
                    ),
                ),
                viewModel.state.value.folders,
            )
        }

    @Test
    fun `a refused grant stores nothing and shows a notice once`() =
        withViewModel { preferences, access, viewModel ->
            access.isRefusing = true

            viewModel.onEvent(LocalFoldersEvent.FolderPicked(MANGA))
            advanceUntilIdle()

            assertEquals("", preferences.localSourceFolders().get())
            assertEquals(LocalFoldersNotice.ADD_FAILED, viewModel.state.value.notice)

            viewModel.onEvent(LocalFoldersEvent.NoticeShown)

            assertNull(viewModel.state.value.notice)
        }

    @Test
    fun `a revoked grant shows as lost on resume and picking it again restores it`() =
        withViewModel { _, access, viewModel ->
            viewModel.onEvent(LocalFoldersEvent.FolderPicked(MANGA))
            advanceUntilIdle()
            access.granted.clear()

            viewModel.onEvent(LocalFoldersEvent.Resumed)
            advanceUntilIdle()

            assertEquals(
                LocalFolderStatus.ACCESS_LOST,
                viewModel.state.value.folders
                    .single()
                    .status,
            )

            viewModel.onEvent(LocalFoldersEvent.FolderPicked(MANGA))
            advanceUntilIdle()

            assertEquals(
                LocalFolderStatus.OK,
                viewModel.state.value.folders
                    .single()
                    .status,
            )
        }

    @Test
    fun `removing a folder drops it and gives its grant back`() =
        withViewModel { preferences, access, viewModel ->
            viewModel.onEvent(LocalFoldersEvent.FolderPicked(MANGA))
            viewModel.onEvent(LocalFoldersEvent.FolderPicked(BOOKS))
            advanceUntilIdle()

            viewModel.onEvent(LocalFoldersEvent.FolderRemoved(MANGA))
            advanceUntilIdle()

            assertEquals(BOOKS, preferences.localSourceFolders().get())
            assertEquals(listOf(MANGA), access.released)
            assertEquals(
                listOf(BOOKS),
                viewModel.state.value.folders
                    .map { it.uri },
            )
        }

    private fun withViewModel(
        block: suspend TestScope.(Preferences, FakeLocalFolderAccess, LocalFoldersViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        val preferences =
            Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
        val access = FakeLocalFolderAccess()
        val viewModel =
            LocalFoldersViewModel(
                preferences = preferences,
                access = access,
                defaultDispatcher = StandardTestDispatcher(testScheduler),
            )

        advanceUntilIdle()
        block(preferences, access, viewModel)
    }

    private companion object {
        const val MANGA = "content://com.android.externalstorage.documents/tree/primary%3AManga"
        const val BOOKS = "content://com.android.externalstorage.documents/tree/1A2B-3C4D%3ABooks"
    }
}
