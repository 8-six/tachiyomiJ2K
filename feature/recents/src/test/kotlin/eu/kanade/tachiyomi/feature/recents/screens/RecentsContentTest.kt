package eu.kanade.tachiyomi.feature.recents.screens

import android.graphics.Bitmap
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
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
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeDensity
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.state.HistoryChapter
import eu.kanade.tachiyomi.feature.recents.state.HistoryEvent
import eu.kanade.tachiyomi.feature.recents.state.HistoryItem
import eu.kanade.tachiyomi.feature.recents.state.RecentsEntry
import eu.kanade.tachiyomi.feature.recents.state.RecentsEvent
import eu.kanade.tachiyomi.feature.recents.state.RecentsGroup
import eu.kanade.tachiyomi.feature.recents.state.RecentsSection
import eu.kanade.tachiyomi.feature.recents.state.RecentsUiState
import eu.kanade.tachiyomi.feature.recents.state.UpdatesChapter
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesItem
import eu.kanade.tachiyomi.feature.recents.state.UpdatesLibraryNotice
import eu.kanade.tachiyomi.feature.recents.state.page
import eu.kanade.tachiyomi.feature.recents.state.toRecentsEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val FRAMES = 12

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class RecentsContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val blue = work(id = 1L, title = "Blue Period")
    private val frieren = work(id = 2L, title = "Frieren: Beyond Journey's End")
    private val lord = work(id = 3L, title = "Lord of Mysteries", kind = MediaKind.NOVEL)
    private val dungeon = work(id = 4L, title = "Delicious in Dungeon")

    private val newChapter =
        RecentsEntry.NewChapter(
            UpdatesItem(
                key = "2|/f41",
                work = frieren,
                chapter = updatesChapter(path = "/f41", title = "Chapter 41", fetched = 30 * MINUTE),
                extraChapters = emptyList(),
            ),
        )
    private val nextChapter =
        RecentsEntry.Reading(
            HistoryItem(
                key = "1|/b15",
                work = blue,
                chapter = historyChapter(path = "/b15", title = "Chapter 15", number = 15.0, lastRead = 0L),
                lastRead = NOW - 2 * HOUR,
                isNextChapter = true,
                extraChapters =
                    listOf(
                        historyChapter(path = "/b14", title = "Chapter 14", number = 14.0, lastRead = NOW - 2 * HOUR)
                            .copy(isRead = true),
                    ),
            ),
        )
    private val unfinished =
        RecentsEntry.Reading(
            HistoryItem(
                key = "4|/d7",
                work = dungeon,
                chapter =
                    historyChapter(path = "/d7", title = "Chapter 7", number = 7.0, lastRead = NOW - DAY)
                        .copy(pagesLeft = 12L),
                lastRead = NOW - DAY,
                isNextChapter = false,
                extraChapters = emptyList(),
            ),
        )
    private val addition =
        RecentsEntry.Addition(
            item =
                UpdatesItem(
                    key = "3|/l1",
                    work = lord,
                    chapter = updatesChapter(path = "/l1", title = "Volume 1 Chapter 1", fetched = 3 * DAY),
                    extraChapters = emptyList(),
                ),
            dateAdded = NOW - 3 * DAY,
        )

    // What the list is changed to after it was shown.
    private var changed by mutableStateOf<RecentsUiState?>(null)

    private val grouped =
        RecentsUiState(
            isLoading = false,
            builtAt = NOW,
            sections =
                listOf(
                    RecentsSection(group = RecentsGroup.NEW_CHAPTERS, entries = listOf(newChapter)),
                    RecentsSection(group = RecentsGroup.CONTINUE_READING, entries = listOf(nextChapter, unfinished)),
                    RecentsSection(group = RecentsGroup.NEW_ADDITIONS, entries = listOf(addition)),
                ),
        )

    private val flat =
        grouped.copy(
            isGrouped = false,
            sections =
                listOf(
                    RecentsSection(group = null, entries = listOf(newChapter, nextChapter, unfinished, addition)),
                ),
        )

    @Test
    fun recentsCompactDensity() {
        show(grouped, density = ThemeDensity.COMPACT)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsSpaciousDensity() {
        show(grouped, density = ThemeDensity.SPACIOUS)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsGroupedLight() {
        show(grouped)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun recentsGroupedDark() {
        show(grouped, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsAllTitleFirstWithNovelChips() {
        show(flat.copy(isTitleFirst = true, hasNovels = true, isRemoveButtonShown = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun recentsPortuguese() {
        show(grouped)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun recentsFontScale13() {
        show(grouped)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun recentsEmpty() {
        show(RecentsUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the grouped sections end with the way to their whole list`() {
        val opened = mutableListOf<RecentsGroup>()

        show(state = grouped, onViewAll = { group -> opened += group })
        composeRule.onNodeWithText("View all updates").performScrollTo().performClick()
        composeRule.onNodeWithText("View history").performScrollTo().performClick()

        assertEquals(listOf(RecentsGroup.NEW_CHAPTERS, RecentsGroup.CONTINUE_READING), opened)
    }

    @Test
    fun `pulling down updates the library`() {
        val events = mutableListOf<RecentsEvent>()

        show(state = grouped, onEvent = { event -> events += event })
        composeRule.onNodeWithTag(RECENTS_LIST_TAG).performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        assertTrue(RecentsEvent.LibraryUpdateRequested in events)
    }

    @Test
    fun `the updating snackbar shows once and its Cancel stops the update`() {
        val events = mutableListOf<RecentsEvent>()
        val state = grouped.copy(libraryUpdateNotice = UpdatesLibraryNotice.STARTED)

        show(state = state, onEvent = { event -> events += event })
        composeRule.onNodeWithText("Updating library").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(RecentsEvent.LibraryUpdateNoticeShown, RecentsEvent.LibraryUpdateCancelled),
            events,
        )
    }

    @Test
    fun `covers open the series and rows open their chapters`() {
        val opened = mutableListOf<String>()

        show(
            state = grouped,
            onWorkClick = { work -> opened += "work ${work.key.path}" },
            onChapterClick = { work, path -> opened += "chapter ${work.key.path} $path" },
        )

        composeRule.onNodeWithContentDescription("Lord of Mysteries").performClick()
        composeRule.onNodeWithText("Chapter 41").performClick()
        composeRule.onNodeWithText("Chapter 15").performClick()

        assertEquals(listOf("work /3", "chapter /2 /f41", "chapter /1 /b15"), opened)
    }

    @Test
    fun `swiping a reading row removes its history and a new chapter row marks it read`() {
        val events = mutableListOf<RecentsEvent>()

        show(state = grouped, onEvent = { event -> events += event })

        composeRule.onNodeWithText("Chapter 7").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Chapter 41").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(
            RecentsEvent.HistoryChanged(HistoryEvent.ChapterHistoryRemoved(work = dungeon.key, chapterPath = "/d7")),
            events[0],
        )
        assertTrue((events[1] as RecentsEvent.HistoryChanged).event is HistoryEvent.ChapterHistoryRestored)
        assertEquals(
            RecentsEvent.UpdatesChanged(
                UpdatesEvent.ReadChanged(work = frieren.key, chapterPath = "/f41", isRead = true),
            ),
            events[2],
        )
    }

    @Test
    fun `a long press on a reading row opens the reset dialog`() {
        val events = mutableListOf<RecentsEvent>()

        show(state = grouped, onEvent = { events += it })

        composeRule.onNodeWithText("Chapter 15").performTouchInput { longClick() }
        composeRule.onNodeWithText("This will remove the read date of \"Chapter 14\". Are you sure?").assertExists()
        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(
            listOf<RecentsEvent>(
                RecentsEvent.HistoryChanged(HistoryEvent.ChapterHistoryRemoved(work = blue.key, chapterPath = "/b14")),
            ),
            events,
        )
    }

    @Test
    fun `the remove button resets the chapter that was read last`() {
        val events = mutableListOf<RecentsEvent>()

        val section = RecentsSection(group = null, entries = listOf(nextChapter))

        show(state = flat.copy(sections = listOf(section)), onEvent = { events += it })

        composeRule.onNodeWithContentDescription("Remove from history").performClick()
        composeRule.onNodeWithText("Reset").performClick()

        assertEquals(
            listOf<RecentsEvent>(
                RecentsEvent.HistoryChanged(HistoryEvent.ChapterHistoryRemoved(work = blue.key, chapterPath = "/b14")),
            ),
            events,
        )
    }

    @Test
    fun `rows and links move to their places at once, never drawn over each other`() = movesAtOnce(false)

    // The shell lays its pages out under the shared covers' transition, which measures everything twice.
    @Test
    fun `rows move at once under the shared covers' transition`() = movesAtOnce(true)

    private fun movesAtOnce(isInTransition: Boolean) {
        show(grouped, isInTransition = isInTransition)
        composeRule.waitForIdle()
        val before = screen()

        composeRule.mainClock.autoAdvance = false

        changed = grouped.copy(sections = grouped.sections.drop(1))
        val frames =
            List(FRAMES) {
                composeRule.mainClock.advanceTimeByFrame()
                screen()
            }

        composeRule.mainClock.advanceTimeBy(2_000L)
        val settled = screen()

        assertFalse(before.sameAs(settled))
        assertEquals(
            emptyList<Int>(),
            frames.indices.filterNot { index -> frames[index].sameAs(before) || frames[index].sameAs(settled) },
        )
    }

    private fun screen(): Bitmap = composeRule.onRoot().captureToImage().asAndroidBitmap()

    @Suppress("LongParameterList") // The state, the theme switch and the three callbacks the screen takes.
    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: RecentsUiState,
        darkTheme: Boolean = false,
        onEvent: (RecentsEvent) -> Unit = {},
        onWorkClick: (RecentsWork) -> Unit = {},
        onChapterClick: (RecentsWork, String) -> Unit = { _, _ -> },
        onViewAll: (RecentsGroup) -> Unit = {},
        isInTransition: Boolean = false,
        density: ThemeDensity = ThemeDensity.COMFORTABLE,
    ) {
        val cover = Bitmap.createBitmap(15, 22, Bitmap.Config.ARGB_8888).apply { eraseColor(COVER_COLOR) }.asImage()

        composeRule.setContent {
            CompositionLocalProvider(
                LocalInspectionMode provides true,
                LocalAsyncImagePreviewHandler provides AsyncImagePreviewHandler { cover },
            ) {
                TachiTheme(darkTheme = darkTheme, dynamicColor = false, density = density) {
                    val snackbar = remember { SnackbarHostState() }

                    InTransition(isInTransition) {
                        RecentsPage(
                            tab = if (state.isGrouped) RecentsViewTab.GROUPED else RecentsViewTab.ALL,
                            state = state.page(state.isGrouped),
                            onEvent = { event -> onEvent(event.toRecentsEvent()) },
                            onTabSelect = {},
                            onDownloadsClick = {},
                            onOptionsClick = {},
                            snackbar = snackbar,
                        ) {
                            RecentsContent(
                                state = changed ?: state,
                                onEvent = onEvent,
                                onWorkClick = onWorkClick,
                                onChapterClick = onChapterClick,
                                snackbar = snackbar,
                                onViewAll = onViewAll,
                            )
                        }
                    }
                }
            }
        }
    }

    @Suppress("ContentSlotReused") // Fixed for the whole test, so the slot never changes branch.
    @Composable
    private fun InTransition(
        isOn: Boolean,
        content: @Composable () -> Unit,
    ) {
        if (isOn) SharedTransitionLayout { content() } else content()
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

        fun updatesChapter(
            path: String,
            title: String,
            fetched: Long,
        ): UpdatesChapter =
            UpdatesChapter(
                path = path,
                title = title,
                number = null,
                scanlator = null,
                isRead = false,
                isBookmarked = false,
                dateFetch = NOW - fetched,
                dateUpload = NOW - fetched - DAY,
            )

        fun historyChapter(
            path: String,
            title: String,
            number: Double,
            lastRead: Long,
        ): HistoryChapter =
            HistoryChapter(
                path = path,
                title = title,
                number = number,
                isRead = false,
                isBookmarked = false,
                pagesLeft = 0L,
                lastRead = lastRead,
                readDuration = 0L,
            )
    }
}
