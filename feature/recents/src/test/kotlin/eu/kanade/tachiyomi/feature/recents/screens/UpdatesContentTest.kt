package eu.kanade.tachiyomi.feature.recents.screens

import android.graphics.Bitmap
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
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
import eu.kanade.tachiyomi.core.preferences.ShowRecentsDls
import eu.kanade.tachiyomi.feature.recents.components.RecentsViewTab
import eu.kanade.tachiyomi.feature.recents.state.RecentsChapterDownload
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadAction
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadButtons
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadStatus
import eu.kanade.tachiyomi.feature.recents.state.UpdatesChapter
import eu.kanade.tachiyomi.feature.recents.state.UpdatesEvent
import eu.kanade.tachiyomi.feature.recents.state.UpdatesItem
import eu.kanade.tachiyomi.feature.recents.state.UpdatesLibraryNotice
import eu.kanade.tachiyomi.feature.recents.state.UpdatesSection
import eu.kanade.tachiyomi.feature.recents.state.UpdatesUiState
import eu.kanade.tachiyomi.feature.recents.state.page
import eu.kanade.tachiyomi.feature.recents.state.toUpdatesEvent
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Instant
import java.time.ZoneId

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 0.85f)
class UpdatesContentTest {
    @get:Rule
    val composeRule = createComposeRule()

    private val blue = work(id = 1L, title = "Blue Period")
    private val frieren = work(id = 2L, title = "Frieren: Beyond Journey's End")
    private val lord = work(id = 3L, title = "Lord of Mysteries", kind = MediaKind.NOVEL)

    private val loaded =
        UpdatesUiState(
            isLoading = false,
            builtAt = NOW,
            sections =
                listOf(
                    UpdatesSection(
                        day = dayStart(daysAgo = 0),
                        seriesCount = 2,
                        items =
                            listOf(
                                UpdatesItem(
                                    key = "1|/b14",
                                    work = blue,
                                    chapter = chapter(path = "/b14", title = "Chapter 14", fetched = 2 * HOUR),
                                    extraChapters =
                                        listOf(
                                            chapter(path = "/b15", title = "Chapter 15", fetched = 2 * HOUR),
                                            chapter(
                                                path = "/b13",
                                                title = "Chapter 13",
                                                fetched = 2 * HOUR,
                                                isRead = true,
                                            ),
                                        ),
                                ),
                                UpdatesItem(
                                    key = "2|/f41",
                                    work = frieren,
                                    chapter = chapter(path = "/f41", title = "Chapter 41", fetched = 3 * HOUR),
                                    extraChapters = emptyList(),
                                ),
                            ),
                    ),
                    UpdatesSection(
                        day = dayStart(daysAgo = 1),
                        seriesCount = 1,
                        items =
                            listOf(
                                UpdatesItem(
                                    key = "3|/l3",
                                    work = lord,
                                    chapter = chapter(path = "/l3", title = "Volume 1 Chapter 3", fetched = DAY + HOUR),
                                    extraChapters = emptyList(),
                                ),
                            ),
                    ),
                ),
        )

    // One chapter in each state: Chapter 14 not downloaded, 15 at 40 %, 13 downloaded, 41 queued, Lord failed.
    private val withDownloads =
        loaded.copy(
            downloads =
                RecentsDownloadButtons(
                    mode = ShowRecentsDls.All,
                    works =
                        mapOf(
                            blue.key to
                                mapOf(
                                    "/b14" to RecentsChapterDownload(RecentsDownloadStatus.NOT_DOWNLOADED),
                                    "/b15" to
                                        RecentsChapterDownload(RecentsDownloadStatus.DOWNLOADING, progress = 0.4f),
                                    "/b13" to RecentsChapterDownload(RecentsDownloadStatus.DOWNLOADED),
                                ),
                            frieren.key to mapOf("/f41" to RecentsChapterDownload(RecentsDownloadStatus.QUEUED)),
                            lord.key to mapOf("/l3" to RecentsChapterDownload(RecentsDownloadStatus.ERROR)),
                        ),
                ),
        )

    @Test
    fun `a row at rest draws nothing behind it until it is swiped`() {
        show(state = loaded)

        composeRule.onNodeWithTag(UPDATES_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).assertDoesNotExist()
        composeRule.onNodeWithText("Chapter 41").performTouchInput {
            down(center)
            moveBy(Offset(x = -width / 3f, y = 0f))
        }

        composeRule.onAllNodesWithTag(UPDATES_SWIPE_BACKGROUND_TAG, useUnmergedTree = true).onFirst().assertExists()
    }

    @Test
    fun updatesLight() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun updatesDark() {
        show(loaded, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun updatesWithTimeCollapsedAndNovelChips() {
        show(loaded.copy(hasNovels = true, isUpdatedTimeShown = true, isCollapsedByDefault = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun updatesTitleFirstSortedByFetch() {
        show(loaded.copy(isTitleFirst = true, isUpdatedTimeShown = true, isSortedByFetch = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun updatesLastUpdated() {
        show(loaded.copy(lastUpdatedAt = NOW - 2 * HOUR))
        composeRule.onRoot().captureRoboImage()
        composeRule.onAllNodesWithText("Library last updated", substring = true).assertCountEquals(1)
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun updatesPortuguese() {
        show(loaded.copy(isUpdatedTimeShown = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "w452dp-h985dp-450dpi", fontScale = 1.3f)
    fun updatesFontScale13() {
        show(loaded)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun updatesEmpty() {
        show(UpdatesUiState(isLoading = false))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun updatesDownloadStatesLight() {
        show(withDownloads)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "+night", fontScale = 0.85f)
    fun updatesDownloadStatesDark() {
        show(withDownloads, darkTheme = true)
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    @Config(qualifiers = "pt-rBR-w452dp-h985dp-450dpi", fontScale = 0.85f)
    fun updatesDownloadStatesPortuguese() {
        show(withDownloads.copy(isUpdatedTimeShown = true))
        composeRule.onRoot().captureRoboImage()
    }

    @Test
    fun `each download state names itself and downloading or retrying happen on tap`() {
        val events = mutableListOf<UpdatesEvent>()

        show(state = withDownloads, onEvent = { event -> events += event })

        composeRule.onNodeWithContentDescription("Downloading, 40%").assertExists()
        composeRule.onNodeWithContentDescription("Downloaded").assertExists()
        composeRule.onNodeWithContentDescription("Queued for download").assertExists()
        composeRule.onNodeWithContentDescription("Download").performClick()
        composeRule.onNodeWithContentDescription("Download failed, tap to retry").performClick()

        assertEquals(
            listOf(
                download(blue, "/b14", RecentsDownloadAction.DOWNLOAD),
                download(lord, "/l3", RecentsDownloadAction.RETRY),
            ),
            events,
        )
    }

    @Test
    fun `queued, downloading and downloaded chapters ask in a menu first`() {
        val events = mutableListOf<UpdatesEvent>()

        show(state = withDownloads, onEvent = { event -> events += event })

        composeRule.onNodeWithContentDescription("Queued for download").performClick()
        composeRule.onNodeWithText("Start downloading now").performClick()
        composeRule.onNodeWithContentDescription("Downloading, 40%").performClick()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.onNodeWithContentDescription("Downloaded").performClick()
        composeRule.onNodeWithText("Delete").performClick()

        assertEquals(
            listOf(
                download(frieren, "/f41", RecentsDownloadAction.START_NOW),
                download(blue, "/b15", RecentsDownloadAction.CANCEL),
                download(blue, "/b13", RecentsDownloadAction.DELETE),
            ),
            events,
        )
    }

    @Test
    fun `no download button shows while the option is Never`() {
        show(withDownloads.copy(downloads = withDownloads.downloads.copy(mode = ShowRecentsDls.None)))

        composeRule.onNodeWithContentDescription("Download").assertDoesNotExist()
        composeRule.onNodeWithContentDescription("Downloaded").assertDoesNotExist()
    }

    @Test
    fun `the updating snackbar shows once and its Cancel stops the update`() {
        val events = mutableListOf<UpdatesEvent>()
        val state = loaded.copy(libraryUpdateNotice = UpdatesLibraryNotice.STARTED)

        show(state = state, onEvent = { event -> events += event })
        composeRule.onNodeWithText("Updating library").assertExists()
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(UpdatesEvent.LibraryUpdateNoticeShown, UpdatesEvent.LibraryUpdateCancelled),
            events,
        )
    }

    @Test
    fun `the cover opens the series and the rows open their chapters`() {
        val opened = mutableListOf<String>()

        show(
            state = loaded,
            onWorkClick = { work -> opened += "work ${work.key.path}" },
            onChapterClick = { work, path -> opened += "chapter ${work.key.path} $path" },
        )

        composeRule.onNodeWithContentDescription("Frieren: Beyond Journey's End").performClick()
        composeRule.onNodeWithText("Chapter 14").performClick()
        composeRule.onNodeWithText("Chapter 15").performClick()

        assertEquals(listOf("work /2", "chapter /1 /b14", "chapter /1 /b15"), opened)
    }

    @Test
    fun `a folded chapter shows its scanlator when two copies share a number`() {
        val conflict =
            UpdatesItem(
                key = "1|/b14",
                work = blue,
                chapter =
                    chapter(path = "/b14", title = "Chapter 14", fetched = 2 * HOUR).copy(
                        number = 14.0,
                        scanlator = "Group A",
                    ),
                extraChapters =
                    listOf(
                        chapter(path = "/b15", title = "Chapter 14 alternate", fetched = 2 * HOUR).copy(
                            number = 14.0,
                            scanlator = "Group B",
                        ),
                    ),
            )
        val section = UpdatesSection(day = dayStart(daysAgo = 0), seriesCount = 1, items = listOf(conflict))

        show(loaded.copy(sections = listOf(section)))

        composeRule.onNodeWithText("Group B").assertExists()
    }

    @Test
    fun `the arrow folds the day's other chapters`() {
        val events = mutableListOf<UpdatesEvent>()

        show(state = loaded, onEvent = { event -> events += event })

        composeRule.onNodeWithContentDescription("Show fewer chapters").performClick()

        assertEquals(listOf<UpdatesEvent>(UpdatesEvent.ExpandToggled("1|/b14")), events)
    }

    @Test
    fun `a swipe marks the chapter read and undo marks it unread again`() {
        val events = mutableListOf<UpdatesEvent>()

        show(state = loaded, onEvent = { event -> events += event })

        composeRule.onNodeWithText("Chapter 41").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Marked as read").assertExists()
        composeRule.onNodeWithText("Undo").performClick()
        composeRule.waitForIdle()

        assertEquals(
            listOf(
                UpdatesEvent.ReadChanged(work = frieren.key, chapterPath = "/f41", isRead = true),
                UpdatesEvent.ReadChanged(work = frieren.key, chapterPath = "/f41", isRead = false),
            ),
            events,
        )
    }

    @Suppress("LongParameterList") // The state, the theme switch and the three callbacks the screen takes.
    @OptIn(ExperimentalCoilApi::class)
    private fun show(
        state: UpdatesUiState,
        darkTheme: Boolean = false,
        onEvent: (UpdatesEvent) -> Unit = {},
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
                        tab = RecentsViewTab.UPDATES,
                        state = state.page(),
                        onEvent = { event -> onEvent(event.toUpdatesEvent()) },
                        onTabSelect = {},
                        onDownloadsClick = {},
                        onOptionsClick = {},
                        snackbar = snackbar,
                    ) {
                        UpdatesContent(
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

    private fun download(
        work: RecentsWork,
        chapterPath: String,
        action: RecentsDownloadAction,
    ): UpdatesEvent =
        UpdatesEvent.DownloadRequested(
            RecentsDownloadRequest(
                chapter = RecentsDownloadChapter(work = work.key, chapterPath = chapterPath),
                action = action,
            ),
        )

    private companion object {
        const val COVER_COLOR = 0xFF5B7DB1.toInt()
        const val MINUTE = 60_000L
        const val HOUR = 60 * MINUTE
        const val DAY = 24 * HOUR
        const val NOW = 1_797_508_800_000L

        fun dayStart(daysAgo: Long): Long {
            val zone = ZoneId.systemDefault()
            val today = Instant.ofEpochMilli(NOW).atZone(zone).toLocalDate()

            return today
                .minusDays(daysAgo)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        }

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

        fun chapter(
            path: String,
            title: String,
            fetched: Long,
            isRead: Boolean = false,
        ): UpdatesChapter =
            UpdatesChapter(
                path = path,
                title = title,
                number = null,
                scanlator = null,
                isRead = isRead,
                isBookmarked = false,
                dateFetch = NOW - fetched,
                dateUpload = NOW - fetched - DAY,
            )
    }
}
