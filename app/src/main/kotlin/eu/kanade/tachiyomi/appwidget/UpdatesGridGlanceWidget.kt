package eu.kanade.tachiyomi.appwidget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.GlanceTheme
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import eu.kanade.tachiyomi.App

/** J2K's recent updates widget: a grid of the covers of the library works updated last. */
class UpdatesGridGlanceWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val sizes = GlanceAppWidgetManager(context).getAppWidgetSizes(id)
        val maxCells =
            sizes
                .maxOfOrNull { size ->
                    UpdatesWidgetGrid.fitting(widthDp = size.width.value, heightDp = size.height.value).cellCount
                }
                ?: UpdatesWidgetGrid.MAX_CELLS
        val data = (context.applicationContext as App).graph.updatesWidgetLoader.load(maxCells)

        provideContent { GlanceTheme { UpdatesWidget(data) } }
    }
}
