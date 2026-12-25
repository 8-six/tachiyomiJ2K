package eu.kanade.tachiyomi.data.download

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.download.DownloadChapter
import eu.kanade.tachiyomi.core.download.DownloadFailures
import eu.kanade.tachiyomi.core.download.DownloadProgress
import eu.kanade.tachiyomi.core.download.DownloadQueueState
import eu.kanade.tachiyomi.core.download.DownloadSource
import eu.kanade.tachiyomi.core.download.DownloadStatus
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.DownloadTask
import eu.kanade.tachiyomi.core.download.DownloadWork
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class AndroidDownloadNotifierTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val manager = checkNotNull(application.getSystemService(NotificationManager::class.java))
    private val shadow = shadowOf(manager)
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("download-notifier-test-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val notifier = AndroidDownloadNotifier(preferences = preferences, context = application)
    private val target =
        DownloadTarget(
            work = DownloadWork(source = DownloadSource(1L, "Source"), path = "/work", title = "One Piece"),
            chapter = DownloadChapter(path = "/chapter", title = "Chapter 1", scanlator = null, sourceOrder = 1L),
        )

    @Before
    fun setUp() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadow.setNotificationsEnabled(true)
    }

    @Test
    fun `progress notification shows work and chapter with progress`() {
        val task =
            DownloadTask(
                target = target,
                status = DownloadStatus.DOWNLOADING,
                progress = DownloadProgress(downloadedFiles = 2, totalFiles = 5),
            )
        val state = DownloadQueueState(tasks = listOf(task), isPaused = false)

        notifier.showProgress(state)

        val notification = checkNotNull(shadow.getNotification(PROGRESS_ID))
        val extras = checkNotNull(notification.extras)

        assertEquals("One Piece - Chapter 1", extras.getString(Notification.EXTRA_TITLE))
        assertEquals("2 of 5 files", extras.getString(Notification.EXTRA_TEXT))
        assertEquals(5, extras.getInt(Notification.EXTRA_PROGRESS_MAX))
        assertEquals(2, extras.getInt(Notification.EXTRA_PROGRESS))
        assertNotNull(manager.getNotificationChannel("downloads"))
    }

    @Test
    fun `progress notification hides work and chapter when content is hidden`() {
        preferences.hideNotificationContent().set(true)
        val task = DownloadTask(target = target, status = DownloadStatus.DOWNLOADING)
        val state = DownloadQueueState(tasks = listOf(task), isPaused = false)

        notifier.showProgress(state)

        val extras = checkNotNull(checkNotNull(shadow.getNotification(PROGRESS_ID)).extras)

        assertEquals("Downloading chapters", extras.getString(Notification.EXTRA_TITLE))
        assertEquals("Download in progress", extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun `finished queue with error shows error notification and clears progress`() {
        val failed = DownloadTask(target = target, status = DownloadStatus.ERROR, error = "HTTP 500")
        val state = DownloadQueueState(tasks = listOf(failed), isPaused = false)

        notifier
            .showProgress(
                DownloadQueueState(tasks = listOf(DownloadTask(target = target, status = DownloadStatus.DOWNLOADING))),
            )
        notifier.onFinished(state)

        assertNull(shadow.getNotification(PROGRESS_ID))
        val notification = checkNotNull(shadow.getNotification(ERROR_ID))
        val extras = checkNotNull(notification.extras)

        assertEquals("One Piece - Chapter 1", extras.getString(Notification.EXTRA_TITLE))
        assertEquals("HTTP 500", extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun `a failure of the downloader is said in words`() {
        val failed = DownloadTask(target = target, status = DownloadStatus.ERROR, error = DownloadFailures.NO_FOLDER)

        notifier.onFinished(DownloadQueueState(tasks = listOf(failed)))

        val shown = checkNotNull(shadow.getNotification(ERROR_ID))

        assertEquals(
            application.getString(R.string.download_error_no_folder),
            shown.extras.getString(Notification.EXTRA_TEXT),
        )
    }

    @Test
    fun `finished queue without errors clears progress and error notifications`() {
        val done = DownloadTask(target = target, status = DownloadStatus.DOWNLOADED)

        notifier
            .showProgress(
                DownloadQueueState(tasks = listOf(DownloadTask(target = target, status = DownloadStatus.DOWNLOADING))),
            )
        notifier.onFinished(DownloadQueueState(tasks = listOf(done), isPaused = false))

        assertNull(shadow.getNotification(PROGRESS_ID))
        assertNull(shadow.getNotification(ERROR_ID))
    }

    @Test
    fun `already notified error is not posted again until the task changes`() {
        val failed = DownloadTask(target = target, status = DownloadStatus.ERROR, error = "HTTP 500")
        val state = DownloadQueueState(tasks = listOf(failed), isPaused = false)

        notifier.onFinished(state)
        assertNotNull(shadow.getNotification(ERROR_ID))

        manager.cancel(ERROR_ID)
        notifier.onFinished(state)
        assertNull(shadow.getNotification(ERROR_ID))

        val retried = DownloadTask(target = target, status = DownloadStatus.QUEUED)

        notifier.onFinished(DownloadQueueState(tasks = listOf(retried), isPaused = false))
        notifier.onFinished(state)
        assertNotNull(shadow.getNotification(ERROR_ID))
    }

    @Test
    fun `a changed error for the same task is notified again`() {
        val first = DownloadTask(target = target, status = DownloadStatus.ERROR, error = "HTTP 500")

        notifier.onFinished(DownloadQueueState(tasks = listOf(first), isPaused = false))
        manager.cancel(ERROR_ID)
        val second = DownloadTask(target = target, status = DownloadStatus.ERROR, error = "HTTP 404")

        notifier.onFinished(DownloadQueueState(tasks = listOf(second), isPaused = false))

        val extras = checkNotNull(checkNotNull(shadow.getNotification(ERROR_ID)).extras)

        assertEquals("HTTP 404", extras.getString(Notification.EXTRA_TEXT))
    }

    @Test
    fun `disabled notifications are not posted`() {
        shadow.setNotificationsEnabled(false)
        val task = DownloadTask(target = target, status = DownloadStatus.DOWNLOADING)

        notifier.showProgress(DownloadQueueState(tasks = listOf(task), isPaused = false))

        assertTrue(shadow.getAllNotifications().isEmpty())
    }

    private companion object {
        const val PROGRESS_ID = 4100
        const val ERROR_ID = 4101
    }
}
