package eu.kanade.tachiyomi.feature.recents.screens

import android.graphics.Bitmap
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import coil3.annotation.ExperimentalCoilApi
import coil3.asImage
import coil3.compose.AsyncImagePreviewHandler
import coil3.compose.LocalAsyncImagePreviewHandler
import com.github.takahirom.roborazzi.captureRoboImage
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.LOADING_DELAY_MILLIS
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.HistoryUiState
import eu.kanade.tachiyomi.feature.recents.state.UpdatesLibraryNotice
import eu.kanade.tachiyomi.feature.recents.state.page
import eu.kanade.tachiyomi.feature.recents.state.toHistoryEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class HistoryContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val blue = work(id = 1L, title = "Blue Period")
    private val frieren = work(id = 2L, title = "Frieren: Beyond Journey's End")
    private val lord = work(id = 3L, title = "Lord of Mysteries", kind = MediaKind.NOVEL)

    private val loaded =
        HistoryUiState(
            isLoading = false,
            builtAt = NOW,
            items =
                listOf(
                    HistoryItem(
                        key = "1|/b12",
                        work = blue,
                        chapter = chapter(path = "/b13", title = "Chapter 13: Paint", number = 13.0, lastRead = 0L),
                        lastRead = NOW - 20 * MINUTE,
                        isNextChapter = true,
                        extraChapters =
                            listOf(
                                chapter(
                                    path = "/b12",
                                    title = "Chapter 12",
                                    number = 12.0,
                                    isRead = true,
                                    lastRead = NOW - 20 * MINUTE,
                                ),
                                chapter(
                                    path = "/b11",
                                    title = "Chapter 11",
                                    number = 11.0,
                                    isRead = true,
                                    lastRead = NOW - 2 * HOUR,
                                ),
                            ),
                    ),
                    HistoryItem(
                        key = "2|/f40",
                        work = frieren,
                        chapter =
                            chapter(
                                path = "/f40",
                                title = "Chapter 40",
                                number = 40.0,
                                pagesLeft = 7L,
                                lastRead = NOW - 5 * HOUR,
                            ),
                        lastRead = NOW - 5 * HOUR,
                        isNextChapter = false,
                        extraChapters = emptyList(),
                    ),
                    HistoryItem(
                        key = "3|/l2",
                        work = lord,
                        chapter =
                            chapter(
                                path = "/l2",
                                title = "Volume 1 Chapter 2",
                                number = 2.0,
                                isRead = true,
                                lastRead = NOW - 3 * DAY,
                            ),
                        lastRead = NOW - 3 * DAY,
                        isNextChapter = false,
                        extraChapters = emptyList(),
                    ),
                ),
        )

    @Test
    fun `a novel says how much of it was read, never its pages`() {
        val novel = work(id = 4L, title = "Novel", kind = MediaKind.NOVEL)
        val rows =
            listOf(100L, 65L).map { left ->
                HistoryItem(
                    key = "4|/$left",
                    work = novel,
                    chapter =
                        chapter(
                            path = "/$left",
                            title = "Chapter $left",
                            number = 1.0,
                            pagesLeft = left,
                            lastRead = NOW - 5 * HOUR,
                        ),
                    lastRead = NOW - 5 * HOUR,
                    isNextChapter = false,
                    extraChapters = emptyList(),
                )
            }

        show(state = loaded.copy(items = rows))

        composeRule.onNodeWithText("35% read", substring = true).assertExists()
        composeRule.onNodeWithText("pages left", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("\n0% read", substring = true).assertDoesNotExist()
    }

    @Test
    fun `a row at rest draws nothing behind it until it is swiped`() {
        show(state = loaded)

        composeRule.onNodeWithTag(HISTORY_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Chapter 40").performTouchInput {
            down(center)
            moveBy(Offset(x = -width / 3f, y = 0f))
        }

        composeRule.onAllNodesWithTag(HISTORY_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).onFirst().assertExists()
    }

    @Test
    fun historyLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun historyDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyExpandedWithNovelChips() {
        show(loaded.copy(hasNovels = true, toggledKeys = setOf("1|/b12")))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyTitleFirstWithoutRemoveButton() {
        show(loaded.copy(isTitleFirst = true, isRemoveButtonShown = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun historyPortuguese() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun historyFontScale13() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyEmpty() {
        show(HistoryUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun historyLoading() {
        show(HistoryUiState())
        composeRule.mainClock.advanceTimeBy(LOADING_DELAY_MILLIS + 1)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `pulling down updates the library`() {
        val events = mutableListOf<HistoryEvent>()

        show(state = loaded, onEvent = { event -> events += event })
        composeRule.onNodeWithTag(HISTORY_LIST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertTrue(HistoryEvent.LibraryUpdateRequested in events)
    }

    @Test
    fun `the updating snackbar shows once and its Cancel stops the update`() {
        val events = mutableListOf<HistoryEvent>()
        val state = loaded.copy(libraryUpdateNotice = UpdatesLibraryNotice.STARTED)

        show(state = state, onEvent = { event -> events += event })
        composeRule.onNodeWithText("Updating library").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(HistoryEvent.LibraryUpdateNoticeShown, HistoryEvent.LibraryUpdateCancelled),
            events,
        )
    }

    @Test
    fun `the cover opens the series and the row opens its chapter`() {
        val opened = mutableListOf<String>()

        show(
            state = loaded,
            onWorkClick = { work -> opened += "work ${work.key.path}" },
            onChapterClick = { work, path -> opened += "chapter ${work.key.path} $path" },
        )

        composeRule.onNodeWithContentDescription("Frieren: Beyond Journey's End").performClick()
        composeRule.onNodeWithText("Chapter 13: Paint").performClick()

        assertEquals(listOf("work /2", "chapter /1 /b13"), opened)
    }

    @Test
    fun `the cross resets the read chapter or the whole series`() {
        val events = mutableListOf<HistoryEvent>()

        show(state = loaded, onEvent = { event -> events += event })

        composeRule.onAllNodesWithContentDescription("Remove from history").onFirst().performClick()
        composeRule.onNodeWithText("This will remove the read date of \"Chapter 12\". Are you sure?").assertExists()
        composeRule.onNodeWithText("Reset").performClick()
        composeRule.onAllNodesWithContentDescription("Remove from history").onFirst().performClick()
        composeRule.onNodeWithText("Reset all chapters for this series").performClick()
        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(
            listOf(
                HistoryEvent.ChapterHistoryRemoved(work = blue.key, chapterPath = "/b12"),
                HistoryEvent.WorkHistoryRemoved(work = blue.key),
            ),
            events,
        )
    }

    @Test
    fun `a long press opens the reset dialog for the read chapter`() {
        val events = mutableListOf<HistoryEvent>()

        show(state = loaded, onEvent = { event -> events += event })

        composeRule.onNodeWithText("Chapter 13: Paint").performTouchInput { longClick() }
        composeRule.onNodeWithText("This will remove the read date of \"Chapter 12\". Are you sure?").assertExists()
        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(listOf(HistoryEvent.ChapterHistoryRemoved(work = blue.key, chapterPath = "/b12")), events)
    }

    @Test
    fun `a long press on a folded chapter resets that chapter`() {
        val events = mutableListOf<HistoryEvent>()

        show(state = loaded.copy(toggledKeys = setOf("1|/b12")), onEvent = { event -> events += event })

        composeRule.onNodeWithText("Chapter 11").performTouchInput { longClick() }
        composeRule.onNodeWithText("This will remove the read date of \"Chapter 11\". Are you sure?").assertExists()
        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(listOf(HistoryEvent.ChapterHistoryRemoved(work = blue.key, chapterPath = "/b11")), events)
    }

    @Test
    fun `a swipe removes the read date and undo puts it back`() {
        val events = mutableListOf<HistoryEvent>()

        show(state = loaded, onEvent = { event -> events += event })

        composeRule.onNodeWithText("Chapter 40").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(HistoryEvent.ChapterHistoryRemoved(work = frieren.key, chapterPath = "/f40"), events.first())
        assertTrue(events.last() is HistoryEvent.ChapterHistoryRestored)
    }

    @Suppress("LongParameterList") // The state, the theme switch and the three callbacks the screen takes.
    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: HistoryUiState,
        darkTheme: Boolean = false,
        onEvent: (HistoryEvent) -> Unit = {},
        onWorkClick: (RecentsWork) -> Unit = {},
        onChapterClick: (RecentsWork, String) -> Unit = { _, _ -> },
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false) {
                    val snackbar = remember { SnackbarHostState() }

                    RecentsPage(
                        tab = RecentsViewTab.HISTORY,
                        state = state.page(),
                        onEvent = { event -> onEvent(event.toHistoryEvent()) },
                        onTabSelect = {},
                        onDownloadsClick = {},
                        onOptionsClick = {},
                        snackbar = snackbar,
                    ) {
                        HistoryContent(
                            state = state,
                            onEvent = onEvent,
                            onWorkClick = onWorkClick,
                            onChapterClick = onChapterClick,
                            snackbar = snackbar,
                        )
                    }
                }
            }
        }
    }

    private companion object {
        const val COVER_COLOR = 0xFF5B7DB1.toInt()
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
        const val NOW = 1_797_508_800_000L

        fun work(
            id: Long,
            title: String,
            kind: MediaKind = MediaKind.MANGA,
        ): RecentsWork =
            RecentsWork(
                id = id,
                key = WorkKey(sourceId = 1L, path = "/$id"),
                title = title,
                kind = kind,
                coverUrl = "https://example.org/$id.jpg",
                isFavorite = true,
            )

        @Suppress("LongParameterList") // Every field a chapter row can show.
        fun chapter(
            path: String,
            title: String,
            number: Double,
            lastRead: Long,
            isRead: Boolean = false,
            pagesLeft: Long = 0L,
        ): HistoryChapter =
            HistoryChapter(
                path = path,
                title = title,
                number = number,
                isRead = isRead,
                isBookmarked = false,
                pagesLeft = pagesLeft,
                lastRead = lastRead,
                readDuration = 0L,
            )
    }
}
