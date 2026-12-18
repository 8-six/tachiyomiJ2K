package eu.kanade.tachiyomi.appwidget

import android.app.Application
import androidx.glance.appwidget.updateAll
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject

@Inject
@ContributesBinding(AppScope::class)
class GlanceUpdatesWidgetRefresher(
    private val application: Application,
) : UpdatesWidgetRefresher {
    override suspend fun refresh() {
        UpdatesGridGlanceWidget().updateAll(application)
    }
}
