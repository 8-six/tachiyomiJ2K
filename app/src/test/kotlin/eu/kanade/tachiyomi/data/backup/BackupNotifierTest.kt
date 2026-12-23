package eu.kanade.tachiyomi.data.backup

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import eu.kanade.tachiyomi.core.backup.BackupIgnoredItem
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport
import eu.kanade.tachiyomi.core.preferences.AndroidPreferenceStore
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class BackupNotifierTest {
    private val application = RuntimeEnvironment.getApplication() as Application
    private val shadow = shadowOf(application.getSystemService(NotificationManager::class.java))
    private val preferences =
        Preferences(
            AndroidPreferenceStore(
                application.getSharedPreferences("backup-notifier-${System.nanoTime()}", Context.MODE_PRIVATE),
            ),
            PreferenceDefaults(),
        )
    private val notifier = BackupNotifier(application = application, preferences = preferences)

    @Before
    fun setUp() {
        shadowOf(application).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        shadow.setNotificationsEnabled(true)
    }

    @Test
    fun `a restore shows the work and can be stopped, a backup cannot`() {
        notifier.showProgress(isRestore = false)
        assertTrue(progress().actions.isNullOrEmpty())

        notifier.showProgress(isRestore = true)
        assertEquals("Stop", progress().actions.single().title)

        notifier.showRestoreProgress(done = 1, total = 3, title = "One Piece")
        val stop = progress().actions.single()

        assertEquals("One Piece", progress().extras.getString(Notification.EXTRA_TEXT))
        assertEquals(
            RestoreStopReceiver::class.java.name,
            shadowOf(stop.actionIntent)
                .savedIntent
                .component
                ?.className,
        )
    }

    @Test
    fun `hidden content leaves the work out`() {
        preferences.hideNotificationContent().set(true)

        notifier.showRestoreProgress(done = 1, total = 3, title = "One Piece")

        assertNull(progress().extras.getString(Notification.EXTRA_TEXT))
        assertEquals("1/3", progress().extras.getString(Notification.EXTRA_SUB_TEXT))
    }

    @Test
    fun `a new backup can be shared with read access to it`() {
        val uri = "content://documents/backup.tachibk".toUri()

        notifier.showBackupCreated(uri)

        val send = target(result().actions.single())

        assertEquals("Share", result().actions.single().title)
        assertEquals(Intent.ACTION_SEND, send.action)
        assertEquals(uri, IntentCompat.getParcelableExtra(send, Intent.EXTRA_STREAM, Uri::class.java))
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        assertEquals(uri, send.clipData?.getItemAt(0)?.uri)
    }

    @Test
    fun `a finished restore says how long it took, what it skipped, and opens the log`() {
        val log = "content://files/logs/tachiyomi_restore.txt".toUri()

        notifier.showRestoreCompleted(report = report(skipped = 2), elapsedMillis = 62_400L, logUri = log)

        assertEquals(
            "3 entries restored in 01 min, 02 sec, 2 items skipped",
            result().extras.getString(Notification.EXTRA_TEXT),
        )
        val view = target(result().actions.single())

        assertEquals(Intent.ACTION_VIEW, view.action)
        assertEquals(log, view.data)
        assertEquals("text/plain", view.type)
    }

    @Test
    fun `without a log the result has no action`() {
        notifier.showRestoreCompleted(report = report(skipped = 0), elapsedMillis = 900L, logUri = null)

        assertTrue(result().actions.isNullOrEmpty())
    }

    private fun report(skipped: Int) =
        BackupRestoreReport(
            restoredWorks = 3,
            restoredCategories = 0,
            restoredChapters = 0,
            restoredHistoryEntries = 0,
            restoredTracks = 0,
            ignored = List(skipped) { index -> BackupIgnoredItem(location = "entry $index", reason = "broken") },
        )

    // The action opens the system chooser, which carries the real intent.
    private fun target(action: Notification.Action): Intent {
        val chooser = shadowOf(action.actionIntent).savedIntent

        return checkNotNull(IntentCompat.getParcelableExtra(chooser, Intent.EXTRA_INTENT, Intent::class.java))
    }

    private fun progress(): Notification = checkNotNull(shadow.getNotification(PROGRESS_ID))

    private fun result(): Notification = checkNotNull(shadow.getNotification(COMPLETE_ID))

    private companion object {
        const val PROGRESS_ID = -502
        const val COMPLETE_ID = -503
    }
}
