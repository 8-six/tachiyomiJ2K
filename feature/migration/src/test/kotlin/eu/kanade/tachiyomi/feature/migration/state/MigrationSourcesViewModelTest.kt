package eu.kanade.tachiyomi.feature.migration.state

import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceValues.MigrationSourceOrder
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class MigrationSourcesViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val store =
        FakeMigrationStore().apply {
            library +=
                listOf(
                    work(sourceId = 1L, title = "Frieren", source = "mangadex"),
                    work(sourceId = 2L, title = "Dandadan", source = "Comick"),
                    work(sourceId = 2L, title = "Blue Lock", source = "Comick"),
                    work(sourceId = 3L, title = "Berserk", source = null),
                    work(sourceId = 4L, title = "Akira", source = "Batoto", isObsolete = true),
                )
        }

    @Test
    fun `sources are grouped with their counts and sorted by name by default`() =
        runTest {
            val viewModel = MigrationSourcesViewModel(store = store)

            viewModel.refresh()
            advanceUntilIdle()
            val state = viewModel.state.value

            assertFalse(state.isLoading)
            assertEquals(
                listOf("3", "Batoto", "Comick", "mangadex"),
                state.sources.map(MigrationSourceGroup::displayName),
            )
            assertEquals(listOf(1, 1, 2, 1), state.sources.map { group -> group.works.size })
            assertEquals(listOf("Blue Lock", "Dandadan"), state.sources[2].works.map(MigrationLibraryWork::title))
            assertEquals(listOf(false, true, false, false), state.sources.map(MigrationSourceGroup::isObsolete))
        }

    @Test
    fun `most entries puts the biggest source first and obsolete puts missing and orphaned sources first`() =
        runTest {
            val picked = mutableListOf<MigrationSourceOrder>()
            val viewModel = MigrationSourcesViewModel(store = store, onOrderChanged = picked::add)

            viewModel.refresh()
            advanceUntilIdle()
            viewModel.onEvent(MigrationSourcesEvent.OrderSelected(MigrationSourceOrder.MostEntries))

            assertEquals(
                listOf(2L, 3L, 4L, 1L),
                viewModel.state.value.sources
                    .map(MigrationSourceGroup::sourceId),
            )

            viewModel.onEvent(MigrationSourcesEvent.OrderSelected(MigrationSourceOrder.Obsolete))

            // Missing and orphaned sources first, each part by name: "3" before "Batoto", "Comick" before "mangadex".
            assertEquals(
                listOf(3L, 4L, 2L, 1L),
                viewModel.state.value.sources
                    .map(MigrationSourceGroup::sourceId),
            )
            assertEquals(listOf(MigrationSourceOrder.MostEntries, MigrationSourceOrder.Obsolete), picked)
        }

    @Test
    fun `the saved order applies on load`() =
        runTest {
            val viewModel = MigrationSourcesViewModel(store = store, initialOrder = MigrationSourceOrder.MostEntries)

            viewModel.refresh()
            advanceUntilIdle()

            assertEquals(
                2L,
                viewModel.state.value.sources
                    .first()
                    .sourceId,
            )
        }

    @Test
    fun `picking a source shows its works and a refresh without them closes it`() =
        runTest {
            val viewModel = MigrationSourcesViewModel(store = store)

            viewModel.refresh()
            advanceUntilIdle()
            viewModel.onEvent(MigrationSourcesEvent.SourceClicked(2L))

            assertEquals(2, checkNotNull(viewModel.state.value.selectedSource).works.size)

            store.library.removeAll { work -> work.key.sourceId == 2L }
            viewModel.refresh()
            advanceUntilIdle()

            assertNull(viewModel.state.value.selectedSource)
        }

    @Test
    fun `closing a source goes back to the source list`() =
        runTest {
            val viewModel = MigrationSourcesViewModel(store = store)

            viewModel.refresh()
            advanceUntilIdle()
            viewModel.onEvent(MigrationSourcesEvent.SourceClicked(1L))
            viewModel.onEvent(MigrationSourcesEvent.SourceClosed)

            assertNull(viewModel.state.value.selectedSourceId)
        }

    @Test
    fun `source icons follow the icon flow`() =
        runTest {
            val icons = MutableStateFlow(mapOf(1L to "https://example.org/mangadex.png"))
            val viewModel = MigrationSourcesViewModel(store = store, icons = icons)

            advanceUntilIdle()
            assertEquals("https://example.org/mangadex.png", viewModel.state.value.icons[1L])

            icons.value = emptyMap()
            advanceUntilIdle()
            assertEquals(emptyMap<Long, String>(), viewModel.state.value.icons)
        }

    private fun work(
        sourceId: Long,
        title: String,
        source: String?,
        isObsolete: Boolean = false,
    ): MigrationLibraryWork =
        MigrationLibraryWork(
            key = WorkKey(sourceId = sourceId, path = "/$title"),
            title = title,
            kind = MediaKind.MANGA,
            sourceName = source,
            sourceLanguage = if (source == null) "" else "en",
            isSourceObsolete = isObsolete,
        )
}
