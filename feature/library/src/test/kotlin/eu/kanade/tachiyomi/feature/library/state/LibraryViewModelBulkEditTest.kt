package eu.kanade.tachiyomi.feature.library.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import eu.kanade.tachiyomi.domain.library.LibrarySource
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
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
class LibraryViewModelBulkEditTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    private val alpha = WorkKey(sourceId = ONLINE, path = "/a")
    private val beta = WorkKey(sourceId = ONLINE, path = "/b")
    private val local = WorkKey(sourceId = LOCAL, path = "/local")

    @Test
    fun `edit opens with what the picks share, saves for all of them and undo puts them back`() =
        withViewModel { viewModel ->
            pick(viewModel, alpha, beta)
            viewModel.onEvent(LibraryEvent.SelectionEditClicked)
            advanceUntilIdle()

            val form = checkNotNull(viewModel.state.value.bulkEdit)

            assertEquals(2, form.count)
            assertEquals(PublicationStatus.ONGOING.ordinal, form.initialStatus)
            assertEquals(SeriesType.MANGA, form.initialSeriesType)
            assertEquals(listOf(LibraryBulkTag("Action")), form.tags)

            val changed = form.withTagsAdded("Drama").copy(status = LibraryBulkPick.Value(2))

            viewModel.onEvent(LibraryEvent.BulkEditChanged(changed))
            advanceUntilIdle()
            assertEquals(changed, viewModel.state.value.bulkEdit)

            viewModel.onEvent(LibraryEvent.SelectionEdited(changed.toEdit()))
            advanceUntilIdle()

            val notice = checkNotNull(viewModel.state.value.notice)

            assertEquals(LibraryNotice.WorksEdited(id = notice.id), notice)
            assertNull(viewModel.state.value.bulkEdit)
            assertFalse(viewModel.state.value.isSelecting)
            assertEquals(listOf("Action", "Drama"), tagsOf(viewModel, alpha))
            assertEquals(PublicationStatus.COMPLETED, statusOf(viewModel, beta))

            viewModel.onEvent(LibraryEvent.NoticeUndone(notice))
            advanceUntilIdle()

            assertEquals(listOf("Action"), tagsOf(viewModel, alpha))
            assertEquals(PublicationStatus.ONGOING, statusOf(viewModel, beta))
        }

    @Test
    fun `cancel and an edit that keeps everything leave the works and the selection alone`() =
        withViewModel { viewModel ->
            pick(viewModel, alpha)
            viewModel.onEvent(LibraryEvent.SelectionEditClicked)
            advanceUntilIdle()
            viewModel.onEvent(LibraryEvent.BulkEditDismissed)
            advanceUntilIdle()

            assertNull(viewModel.state.value.bulkEdit)
            assertTrue(viewModel.state.value.isSelecting)

            viewModel.onEvent(LibraryEvent.SelectionEditClicked)
            advanceUntilIdle()
            viewModel.onEvent(LibraryEvent.SelectionEdited(checkNotNull(viewModel.state.value.bulkEdit).toEdit()))
            advanceUntilIdle()

            assertNull(viewModel.state.value.notice)
            assertTrue(viewModel.state.value.isSelecting)
        }

    @Test
    fun `edit shows only for online picks and share for any online pick`() =
        withViewModel { viewModel ->
            pick(viewModel, local)

            assertFalse(viewModel.state.value.isBulkEditable)
            assertFalse(viewModel.state.value.isShareable)

            viewModel.onEvent(LibraryEvent.SelectionEditClicked)
            advanceUntilIdle()
            assertNull(viewModel.state.value.bulkEdit)

            pick(viewModel, alpha)

            assertFalse(viewModel.state.value.isBulkEditable)
            assertTrue(viewModel.state.value.isShareable)

            pick(viewModel, local)

            assertTrue(viewModel.state.value.isBulkEditable)
            assertTrue(viewModel.state.value.isShareable)
        }

    @Test
    fun `share puts each online pick's address on its own line in pick order`() =
        withViewModel(links = { key -> "https://example.org${key.path}".takeUnless { key == alpha } }) { viewModel ->
            pick(viewModel, beta, local, alpha)
            viewModel.onEvent(LibraryEvent.SelectionShared)
            advanceUntilIdle()

            assertEquals("https://example.org/b", viewModel.state.value.shareText)

            pick(viewModel, alpha)
            viewModel.onEvent(LibraryEvent.ShareHandled)
            advanceUntilIdle()

            assertNull(viewModel.state.value.shareText)
            assertTrue(viewModel.state.value.isSelecting)
        }

    @Test
    fun `share joins every address and offers nothing when no source gives one`() =
        withViewModel(links = { key -> "https://example.org${key.path}" }) { viewModel ->
            pick(viewModel, alpha, beta)
            viewModel.onEvent(LibraryEvent.SelectionShared)
            advanceUntilIdle()

            assertEquals("https://example.org/a\nhttps://example.org/b", viewModel.state.value.shareText)

            viewModel.onEvent(LibraryEvent.ShareHandled)
            pick(viewModel, alpha, beta)
            pick(viewModel, local)
            viewModel.onEvent(LibraryEvent.SelectionShared)
            advanceUntilIdle()

            assertNull(viewModel.state.value.shareText)
        }

    private fun TestScope.pick(
        viewModel: LibraryViewModel,
        vararg keys: WorkKey,
    ) {
        keys.forEach { key -> viewModel.onEvent(LibraryEvent.EntrySelectionToggled(key)) }
        advanceUntilIdle()
    }

    private fun tagsOf(
        viewModel: LibraryViewModel,
        key: WorkKey,
    ): List<String> = entryOf(viewModel, key).details.content.tags

    private fun statusOf(
        viewModel: LibraryViewModel,
        key: WorkKey,
    ): PublicationStatus = entryOf(viewModel, key).details.publication.status

    private fun entryOf(
        viewModel: LibraryViewModel,
        key: WorkKey,
    ) = checkNotNull(viewModel.state.value.content).entries.first { entry -> entry.work.key == key }

    private fun withViewModel(
        links: LibraryLinks = LibraryLinks { null },
        block: suspend TestScope.(LibraryViewModel) -> Unit,
    ) = runTest(main.testDispatcher) {
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
            val database = TachiDatabase(driver)
            val dispatcher = StandardTestDispatcher(testScheduler)
            val store = FakePreferenceStore()

            store.put("last_used_category", -1)
            seed(database)

            val viewModel =
                LibraryViewModel(
                    preferences =
                        Preferences(
                            store = store,
                            defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                        ),
                    library =
                        LibraryRepository(
                            database = database,
                            ioDispatcher = dispatcher,
                            sourceProvider = { id ->
                                if (id == LOCAL) LibrarySource(name = "Local", isLocal = true) else LibrarySource("Web")
                            },
                            downloadedChapters = { 0 },
                        ),
                    categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                    editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher),
                    importer = LibraryBackupImporter { Result.failure(IllegalStateException("unused")) },
                    downloads = FakeLibraryDownloads(),
                    updates = FakeLibraryUpdateStarter(),
                    links = links,
                    tracking = FakeTrackProgressSync(),
                    defaultDispatcher = dispatcher,
                )

            advanceUntilIdle()
            block(viewModel)
        }
    }

    private fun seed(database: TachiDatabase) {
        val queries = database.libraryQueries

        for (key in listOf(alpha, beta, local)) {
            queries.insertWork(
                source_id = key.sourceId,
                path = key.path,
                title = key.path,
                kind = MediaKind.MANGA.name,
                favorite = true,
                artist = null,
                author = null,
                description = null,
                status = PublicationStatus.ONGOING.ordinal.toLong(),
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )

            val id = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id

            queries.insertWorkGenre(work_id = id, position = 0L, name = "Action")
        }
    }

    private companion object {
        const val ONLINE = 1L
        const val LOCAL = 0L
    }
}
