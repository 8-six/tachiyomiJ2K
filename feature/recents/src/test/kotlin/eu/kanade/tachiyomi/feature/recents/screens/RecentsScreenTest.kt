package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.data.HistoryRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.feature.recents.RecentsGraph
import eu.kanade.tachiyomi.feature.recents.SystemRecentsClock
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.state.FakeLibraryUpdateStarter
import eu.kanade.tachiyomi.feature.recents.state.FakePreferenceStore
import eu.kanade.tachiyomi.feature.recents.state.FakeRecentsDownloads
import eu.kanade.tachiyomi.feature.recents.state.HistoryViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsOptionsViewModel
import eu.kanade.tachiyomi.feature.recents.state.RecentsViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpcomingViewModel
import eu.kanade.tachiyomi.feature.recents.state.UpdatesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

private const val NO_RECENTS = "No recently read or updated series"
private const val NO_HISTORY = "No recently read series"
private const val LOADING = "Loading…"

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w452dp-h985dp-450dpi")
class RecentsScreenTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val driver =
        AndroidSqliteDriver(
            schema = TachiDatabase.Schema,
            context = RuntimeEnvironment.getApplication(),
            name = null,
        )
    private val graph = FakeGraph(TachiDatabase(driver))
    private var tab by mutableStateOf(RecentsViewTab.GROUPED)

    @After
    fun closeDatabase() {
        driver.close()
    }

    @Test
    fun `the list before stays until the next mode is ready`() {
        show()
        composeRule.onNodeWithText(NO_RECENTS).assertIsDisplayed()
        composeRule.mainClock.autoAdvance = false

        tab = RecentsViewTab.HISTORY
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(200)

        composeRule.onNodeWithText("History").assertIsSelected()
        composeRule.onNodeWithText(NO_RECENTS).assertIsDisplayed()
        composeRule.onNodeWithContentDescription(LOADING).assertDoesNotExist()

        graph.historyScheduler.advanceUntilIdle()
        composeRule.mainClock.advanceTimeBy(1_000)

        composeRule.onNodeWithText(NO_HISTORY).assertIsDisplayed()
        composeRule.onNodeWithText(NO_RECENTS).assertDoesNotExist()
    }

    @Test
    fun `a mode that takes long shows that it loads`() {
        show()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        tab = RecentsViewTab.HISTORY
        composeRule.waitForIdle()
        composeRule.mainClock.advanceTimeBy(2_000)

        composeRule.onNodeWithContentDescription(LOADING).assertIsDisplayed()
        composeRule.onNodeWithText(NO_RECENTS).assertDoesNotExist()
    }

    @Test
    fun `a mode opened again keeps its ViewModel and follows the search`() {
        show()

        tab = RecentsViewTab.HISTORY
        composeRule.waitForIdle()
        graph.historyScheduler.advanceUntilIdle()
        composeRule.waitForIdle()

        tab = RecentsViewTab.GROUPED
        composeRule.onNode(hasSetTextAction()).performTextInput("blue")
        composeRule.waitForIdle()

        tab = RecentsViewTab.HISTORY
        composeRule.waitForIdle()
        graph.historyScheduler.advanceUntilIdle()

        composeRule.onNodeWithText("No results found").assertIsDisplayed()
        assertEquals(listOf("recents", "history"), graph.created)
    }

    @Test
    fun `the options open on the page of the mode`() {
        show()
        tab = RecentsViewTab.HISTORY

        composeRule.onNodeWithContentDescription("Display options").performClick()

        composeRule.onNodeWithText("Clear history").assertExists()
    }

    private fun show() {
        composeRule.setContent {
            TachiTheme(dynamicColor = false) {
                RecentsScreen(
                    graph = graph,
                    tab = tab,
                    onTabSelect = { next -> tab = next },
                    onWorkClick = {},
                    onChapterClick = { _, _ -> },
                    onDownloadsClick = {},
                )
            }
        }
    }

    /** An empty library whose history loads only when [historyScheduler] runs. */
    private class FakeGraph(
        private val database: TachiDatabase,
    ) : RecentsGraph {
        val historyScheduler = TestCoroutineScheduler()
        val created = mutableListOf<String>()
        private val slow = StandardTestDispatcher(historyScheduler)
        private val quick = UnconfinedTestDispatcher()
        private val preferences =
            Preferences(
                store = FakePreferenceStore(),
                defaults = PreferenceDefaults(isDynamicColorAvailable = false),
            )

        override val recentsViewModel: RecentsViewModel
            get() {
                created += "recents"

                return RecentsViewModel(
                    preferences = preferences,
                    recents = RecentsRepository(database = database, ioDispatcher = quick),
                    history = HistoryRepository(database = database, ioDispatcher = quick),
                    library = LibraryRepository(database, quick),
                    downloads = FakeRecentsDownloads(),
                    libraryUpdates = FakeLibraryUpdateStarter(),
                    clock = SystemRecentsClock(),
                    defaultDispatcher = quick,
                )
            }

        override val historyViewModel: HistoryViewModel
            get() {
                created += "history"

                return HistoryViewModel(
                    preferences = preferences,
                    recents = RecentsRepository(database = database, ioDispatcher = slow),
                    history = HistoryRepository(database = database, ioDispatcher = slow),
                    downloads = FakeRecentsDownloads(),
                    libraryUpdates = FakeLibraryUpdateStarter(),
                    clock = SystemRecentsClock(),
                    defaultDispatcher = slow,
                )
            }

        override val recentsOptionsViewModel: RecentsOptionsViewModel
            get() =
                RecentsOptionsViewModel(
                    preferences = preferences,
                    history = HistoryRepository(database = database, ioDispatcher = quick),
                )

        override val updatesViewModel: UpdatesViewModel
            get() = error("No test opens Updates")

        override val upcomingViewModel: UpcomingViewModel
            get() = error("No test opens Upcoming")
    }
}
