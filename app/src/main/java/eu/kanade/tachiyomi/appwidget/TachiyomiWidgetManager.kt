package eu.kanade.tachiyomi.appwidget

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import androidx.core.content.edit
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.setWidgetPreviews
import kotlinx.coroutines.delay
import timber.log.Timber
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds

class TachiyomiWidgetManager {
    @SuppressLint("CheckResult")
    suspend fun Context.init() {
        val manager = GlanceAppWidgetManager(this)
        if (manager.getGlanceIds(UpdatesGridGlanceWidget::class.java).isNotEmpty()) {
            UpdatesGridGlanceWidget().loadData()
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            // 8SIX: the picker preview reads the recent updates and renders a widget. Done at every
            // start it competed with the first screen for the CPU and the database; once a day, a bit
            // after start, keeps the preview fresh enough
            val prefs = getSharedPreferences("widget_previews", Context.MODE_PRIVATE)
            val now = System.currentTimeMillis()
            if (now - prefs.getLong("last_set", 0L) < TimeUnit.DAYS.toMillis(1)) return
            delay(15.seconds)
            try {
                manager.setWidgetPreviews<UpdatesGridGlanceReceiver>()
                prefs.edit { putLong("last_set", now) }
            } catch (e: IllegalArgumentException) {
                // Try/catch block as sometime this fails and crashes on certain devices
                Timber.e(e, "Failed to set widget previews")
            }
        }
    }
}
