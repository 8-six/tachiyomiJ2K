package eu.kanade.tachiyomi.ui.navigation

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation3.runtime.NavBackStack
import eu.kanade.tachiyomi.core.data.MergeRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import eu.kanade.tachiyomi.core.ui.R as UiR
import eu.kanade.tachiyomi.feature.manga.R as EntryR

@OptIn(ExperimentalTestApi::class, ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class MergedSourcesPageTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val first = WorkKey(sourceId = 1L, path = "/first")
    private val second = WorkKey(sourceId = 2L, path = "/second")

    @Test
    fun `the page shows the details of the source just picked for them`() {
        withDatabase { database ->
            val graph = graphWithLibrary(database)

            database.insertMember(key = first, author = "First author")
            database.insertMember(key = second, author = "Second author")

            val merged =
                runBlocking {
                    checkNotNull(
                        MergeRepository(database = database, ioDispatcher = UnconfinedTestDispatcher())
                            .merge(baseKey = first, otherKey = second),
                    )
                }

            val route = EntryRoute(sourceId = merged.sourceId, path = merged.path)

            composeRule.setContent {
                TachiTheme(dynamicColor = false) {
                    EntryDestination(graph = graph, route = route, backStack = NavBackStack(route))
                }
            }

            composeRule.waitUntilAtLeastOneExists(hasText("First author", substring = true), timeoutMillis = 5_000)
            composeRule.onNodeWithContentDescription(string(UiR.string.ui_more_options)).performClick()
            composeRule.onNodeWithText(string(EntryR.string.entry_merged_sources)).performClick()
            composeRule.onNodeWithContentDescription("Options of ${second.sourceId}").performClick()
            composeRule.onNodeWithText(string(EntryR.string.entry_merged_info)).performClick()

            composeRule.waitUntilAtLeastOneExists(hasText("Second author", substring = true), timeoutMillis = 5_000)
        }
    }

    private fun TachiDatabase.insertMember(
        key: WorkKey,
        author: String,
    ) {
        libraryQueries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "Merged work",
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = null,
            author = author,
            description = null,
            status = 0,
            thumbnail_url = null,
            date_added = 0,
            chapter_flags = 0,
            viewer_flags = 0,
        )
        libraryQueries.insertChapter(
            work_id = libraryQueries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id,
            path = "${key.path}/1",
            title = "Chapter 1",
            source_order = 0L,
            position = 0,
            read = false,
            bookmarked = false,
        )
    }
}
