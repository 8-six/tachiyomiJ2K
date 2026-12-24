package eu.kanade.tachiyomi.appwidget

import android.util.Log
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.di.ApplicationScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch

/** Hides the covers as soon as the app lock turns on, and shows them again when it turns off, as J2K does. */
@Inject
class UpdatesWidgetLockSync(
    private val preferences: Preferences,
    private val refresher: UpdatesWidgetRefresher,
    @param:ApplicationScope private val scope: CoroutineScope,
) {
    fun start() {
        scope.launch {
            preferences
                .useBiometrics()
                .changes()
                .distinctUntilChanged()
                // The first value is the stored one: the widget already shows it.
                .drop(1)
                .collect { refresh() }
        }
    }

    // A widget host that fails to redraw must not take the app down with it.
    @Suppress("TooGenericExceptionCaught")
    private suspend fun refresh() {
        try {
            refresher.refresh()
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            Log.w(TAG, "Cannot refresh the updates widget", error)
        }
    }

    private companion object {
        const val TAG = "UpdatesWidget"
    }
}
