package eu.kanade.tachiyomi.data.library.update

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.Chapter
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.ReadingPosition
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkChapters
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.track.FakeTrackProgressSync
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadAction
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateWork
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadChapter
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloadRequest
import eu.kanade.tachiyomi.feature.recents.state.RecentsDownloads
import eu.kanade.tachiyomi.feature.recents.state.RecentsQueue
import eu.kanade.tachiyomi.ui.main.EXTRA_CHAPTER_PATH
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class NewChapterActionsTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val dispatcher = UnconfinedTestDispatcher()
    private val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema)
    private val database = TachiDatabase(driver)
    private val library = LibraryRepository(database, dispatcher)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("new-chapters-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val tracking = FakeTrackProgressSync()
    private val deleted = mutableListOf<String>()
    private val downloads =
        object : RecentsDownloads {
            override val queue = flowOf<RecentsQueue?>(null)

            override fun states(chapters: Set<RecentsDownloadChapter>) =
                flowOf(chapters.associateWith { ChapterDownload(ChapterDownloadStatus.DOWNLOADED) })

            override suspend fun run(request: RecentsDownloadRequest) {
                if (request.action == ChapterDownloadAction.DELETE) deleted += request.chapter.chapterPath
            }
        }
    private val key = WorkKey(sourceId = 7L, path = "/work")
    private val update =
        LibraryUpdateNewChapters(
            work = LibraryUpdateWork(key = key, title = "Work"),
            chapterPaths = listOf("/2", "/1"),
            chapterTitles = listOf("Chapter 2", "Chapter 1"),
        )

    @After
    fun closeDriver() {
        driver.close()
    }

    @Test
    fun `a new chapter notification opens the first new chapter and offers J2K's two buttons`() {
        val manager = application.getSystemService(NotificationManager::class.java)

        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadowOf(manager).setNotificationsEnabled(true)

        AndroidLibraryUpdateNotifier(application, preferences).showNewChapters(listOf(update))

        val notification: Notification = shadowOf(manager).getNotification(newChaptersId(key))
        val tapped = shadowOf(notification.contentIntent).savedIntent

        assertEquals("/1", tapped.getStringExtra(EXTRA_CHAPTER_PATH))
        assertEquals(listOf("Mark as read", "View chapters"), notification.actions.map { it.title.toString() })
        assertEquals(
            NewChaptersReadReceiver::class.java.name,
            shadowOf(notification.actions.first().actionIntent).savedIntent.component?.className,
        )

        application.dismissNewChapters(key)

        assertEquals(0, manager.activeNotifications.size)
    }

    @Test
    fun `mark as read marks the chapters, tells the trackers and removes their downloads`() =
        runTest(dispatcher) {
            seed()
            preferences.removeAfterMarkedAsRead().set(true)

            val read =
                NewChaptersRead(
                    library = library,
                    chapters = ChapterRepository(database, dispatcher),
                    tracking = tracking,
                    downloads = downloads,
                    preferences = preferences,
                )

            read.markRead(key = key, paths = listOf("/2", "/1"))

            val stored = checkNotNull(library.getWork(key))

            assertEquals(listOf(true, true), stored.chapters.map { it.isRead })
            assertEquals(listOf(listOf("/2", "/1")), tracking.markedRead.map { it.toList() })
            assertEquals(listOf("/1", "/2"), deleted.sorted())
        }

    private suspend fun seed() {
        library.restoreMissing(
            listOf(
                WorkChapters(
                    work = Work(key = key, title = "Work", kind = MediaKind.MANGA, isFavorite = true),
                    chapters = listOf(chapter("/2", sourceOrder = 0), chapter("/1", sourceOrder = 1)),
                ),
            ),
        )
    }

    private fun chapter(
        path: String,
        sourceOrder: Long,
    ) = Chapter(
        path = path,
        title = path,
        sourceOrder = sourceOrder,
        position = ReadingPosition.Page(0),
        isRead = false,
        isBookmarked = false,
    )
}
