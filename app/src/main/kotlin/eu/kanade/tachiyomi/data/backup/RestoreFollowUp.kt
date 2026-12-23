package eu.kanade.tachiyomi.data.backup

import android.app.Application
import androidx.work.WorkManager
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.backup.BackupConst
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.data.library.update.LibraryUpdateScheduler
import eu.kanade.tachiyomi.extension.ExtensionUpdateSettings
import eu.kanade.tachiyomi.extension.update.scheduleExtensionUpdateCheck

/**
 * J2K's jobs after a restore brought app settings back: the extension update check, the library update and the
 * automatic backup are scheduled again from the restored settings.
 */
@Inject
class RestoreFollowUp(
    private val application: Application,
    private val preferences: Preferences,
    private val extensionSettings: ExtensionUpdateSettings,
    private val libraryUpdates: LibraryUpdateScheduler,
    private val backups: BackupScheduler,
) {
    fun schedule(flags: Int) {
        if (flags and BackupConst.RESTORE_APP_PREFS != BackupConst.RESTORE_APP_PREFS) return

        scheduleExtensionUpdateCheck(WorkManager.getInstance(application), extensionSettings)
        libraryUpdates.schedulePeriodic()
        backups.schedule(preferences.backupInterval().get())
    }
}
