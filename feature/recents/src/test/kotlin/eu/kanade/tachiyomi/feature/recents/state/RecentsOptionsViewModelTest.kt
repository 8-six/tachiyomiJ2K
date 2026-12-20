package eu.kanade.tachiyomi.feature.recents.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.preferences.GroupType
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.core.testing.MainDispatcherExtension
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension

@OptIn(ExperimentalCoroutinesApi::class)
class RecentsOptionsViewModelTest {
    @RegisterExtension
    @JvmField
    val main = MainDispatcherExtension()

    @Test
    fun `the options follow the J2K preferences and write them back`() =
        withOptions { preferences, _, viewModel ->
            preferences.sortFetchedTime().set(true)
            preferences.uniformGrid().set(false)
            preferences.outlineOnCovers().set(false)
            advanceUntilIdle()

            assertTrue(viewModel.options.value.isSortedByFetch)
            assertFalse(viewModel.options.value.isUniformCovers)
            assertFalse(viewModel.options.value.isOutlineOnCovers)

            viewModel.onEvent(RecentsOptionsEvent.TitleFirst(isFirst = true))
            viewModel.onEvent(RecentsOptionsEvent.HistoryGrouping(GroupType.Never))
            viewModel.onEvent(RecentsOptionsEvent.UpdatesCollapsed(isCollapsed = true))
            viewModel.onEvent(RecentsOptionsEvent.RemoveButtonShown(isShown = false))
            viewModel.onEvent(RecentsOptionsEvent.DownloadButtonsShown(ShowRecentsDls.OnlyUnread))
            viewModel.onEvent(RecentsOptionsEvent.UniformCovers(isUniform = true))
            viewModel.onEvent(RecentsOptionsEvent.OutlineOnCovers(isOutlined = true))
            advanceUntilIdle()

            val options = viewModel.options.value

            assertTrue(preferences.showTitleFirstInRecents().get())
            assertEquals(GroupType.Never, preferences.groupChaptersHistory().get())
            assertTrue(options.isTitleFirst)
            assertEquals(GroupType.Never, options.historyGrouping)
            assertTrue(options.isUpdatesCollapsed)
            assertFalse(options.isRemoveButtonShown)
            assertEquals(ShowRecentsDls.OnlyUnread, preferences.showRecentsDownloads().get())
            assertEquals(ShowRecentsDls.OnlyUnread, options.downloadButtons)
            assertTrue(preferences.uniformGrid().get())
            assertTrue(options.isUniformCovers)
            assertTrue(preferences.outlineOnCovers().get())
            assertTrue(options.isOutlineOnCovers)
        }

    @Test
    fun `clearing the history removes every read date`() =
        withOptions { _, database, viewModel ->
            database.libraryQueries.insertWork(
                source_id = 1L,
                path = "/blue",
                title = "Blue Period",
                kind = "MANGA",
                favorite = true,
                artist = null,
                author = null,
                description = null,
                status = 0,
                thumbnail_url = null,
                date_added = 0,
                chapter_flags = 0,
                viewer_flags = 0,
            )
            val workId =
                database.libraryQueries
                    .workByKey(1L, "/blue")
                    .executeAsOne()
                    .id

            database.libraryQueries.insertHistory(
                work_id = workId,
                chapter_path = "/b1",
                last_read = 1_000L,
                read_duration = 0L,
            )

            viewModel.onEvent(RecentsOptionsEvent.HistoryCleared)
            advanceUntilIdle()

            assertTrue(
                database.libraryQueries
                    .historyByWork(workId)
                    .executeAsList()
                    .isEmpty(),
            )
        }

    private fun withOptions(block: suspend TestScope.(Preferences, TachiDatabase, RecentsOptionsViewModel) -> Unit) =
        runTest(main.testDispatcher) {
            JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
                val database = TachiDatabase(driver)
                val preferences =
                    Preferences(
                        store = FakePreferenceStore(),
                        defaults = PreferenceDefaults(isDynamicColorAvailable = false),
                    )
                val history =
                    HistoryRepository(database = database, ioDispatcher = StandardTestDispatcher(testScheduler))

                block(preferences, database, RecentsOptionsViewModel(preferences = preferences, history = history))
            }
        }
}
