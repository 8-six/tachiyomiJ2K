package eu.kanade.tachiyomi.data.updater

import eu.kanade.tachiyomi.updater.AppUpdateChannel
import eu.kanade.tachiyomi.updater.AppUpdateResult

/** GitHub in the app, a fake in tests. */
fun interface AppUpdateSource {
    suspend fun check(channel: AppUpdateChannel): AppUpdateResult
}
