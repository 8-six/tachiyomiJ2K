package eu.kanade.tachiyomi.data.extension

import android.util.Log
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.extension.ExtensionManager
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/**
 * J2K's `getExtensionUpdates`: opening the app reads the repositories again when the last such check is six hours old,
 * so the Browse badge is current between the periodic checks. It posts no notification; the worker does that.
 */
@Inject
@SingleIn(AppScope::class)
class ExtensionOpenCheck(
    private val reader: RepoReader,
    private val manager: ExtensionManager,
    private val preferences: Preferences,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    private var running: Job? = null

    fun onAppOpened() {
        if (running?.isActive == true) return

        running =
            scope.launch {
                checkExtensionsIfDue(preferences = preferences, now = System.currentTimeMillis()) {
                    reader.read() == 0 || manager.available.value.isNotEmpty()
                }
            }
    }
}

private val checkInterval = TimeUnit.HOURS.toMillis(6)

/** Runs [read] when a check is due, and remembers [now] only if it read anything, so a failed one is tried again. */
@Suppress("TooGenericExceptionCaught") // A repository can fail any way; the next opening tries again.
internal suspend fun checkExtensionsIfDue(
    preferences: Preferences,
    now: Long,
    read: suspend () -> Boolean,
) {
    if (now < preferences.lastExtCheck().get() + checkInterval) return

    try {
        if (read()) preferences.lastExtCheck().set(now)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Log.w("ExtensionOpenCheck", "Checking for extension updates failed", e)
    }
}
