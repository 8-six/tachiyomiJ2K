package eu.kanade.tachiyomi.data.updater

import eu.kanade.tachiyomi.updater.AppUpdateResult
import java.io.File

/** What the update dialog starts; WorkManager and the installer in the app, a fake in tests. */
interface AppUpdateActions {
    fun startDownload(update: AppUpdateResult.NewUpdate)

    fun cancelDownload()

    fun install(apk: File)
}
