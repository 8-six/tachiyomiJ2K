package eu.kanade.tachiyomi.ui.updater

import eu.kanade.tachiyomi.data.updater.AppUpdateActions
import eu.kanade.tachiyomi.updater.AppUpdateResult
import java.io.File

internal class RecordingAppUpdateActions : AppUpdateActions {
    val calls = mutableListOf<String>()

    override fun startDownload(update: AppUpdateResult.NewUpdate) {
        calls += "download ${update.apkUrl}"
    }

    override fun cancelDownload() {
        calls += "cancel"
    }

    override fun install(apk: File) {
        calls += "install ${apk.name}"
    }
}
