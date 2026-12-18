package eu.kanade.tachiyomi.appwidget

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import eu.kanade.tachiyomi.R

private val CoverWidth = UpdatesWidgetLoader.COVER_WIDTH_DP.dp
private val CoverHeight = UpdatesWidgetLoader.COVER_HEIGHT_DP.dp

/** The whole widget: J2K's lock message, its empty message, or rows of covers that open their work. */
@Composable
internal fun UpdatesWidget(data: UpdatesWidgetData) {
    val context = LocalContext.current
    val state = data.state

    if (state is UpdatesWidgetState.Covers && state.cells.isNotEmpty()) {
        CoverGrid(data)
    } else {
        val message =
            if (state is UpdatesWidgetState.Locked) {
                R.string.appwidget_unavailable_locked
            } else {
                R.string.no_recent_read_updated_manga
            }

        // The lock message opens the app, which asks to unlock first; the empty one opens Updates.
        Box(
            modifier =
                containerModifier()
                    .clickable(actionStartActivity(updatesWidgetUpdatesIntent(context)))
                    .padding(8.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = context.getString(message),
                style =
                    TextStyle(
                        color = ColorProvider(R.color.appwidget_on_secondary_container),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center,
                    ),
            )
        }
    }
}

@Composable
private fun CoverGrid(data: UpdatesWidgetData) {
    val cells = (data.state as? UpdatesWidgetState.Covers)?.cells.orEmpty()
    val context = LocalContext.current
    val size = LocalSize.current
    val grid = UpdatesWidgetGrid.fitting(widthDp = size.width.value, heightDp = size.height.value)

    Column(
        modifier = containerModifier().clickable(actionStartActivity(updatesWidgetUpdatesIntent(context))),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        cells.take(grid.cellCount).chunked(grid.columns).forEach { row ->
            Row(
                modifier = GlanceModifier.padding(vertical = 4.dp).fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                row.forEach { cell ->
                    Box(modifier = GlanceModifier.padding(horizontal = 3.dp)) {
                        Cover(
                            cell = cell,
                            cover = data.covers[cell.key],
                            modifier =
                                GlanceModifier
                                    .clickable(actionStartActivity(updatesWidgetEntryIntent(context, cell.key))),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Cover(
    cell: UpdatesWidgetCell,
    cover: Bitmap?,
    modifier: GlanceModifier = GlanceModifier,
) {
    val provider =
        cover?.let { bitmap -> ImageProvider(bitmap) } ?: ImageProvider(R.drawable.appwidget_cover_placeholder)

    Image(
        provider = provider,
        contentDescription = cell.title,
        modifier = modifier.size(width = CoverWidth, height = CoverHeight).cornerRadius(R.dimen.appwidget_inner_radius),
        contentScale = ContentScale.Crop,
    )
}

private fun containerModifier(): GlanceModifier =
    GlanceModifier
        .fillMaxSize()
        .background(ImageProvider(R.drawable.appwidget_background))
        .appWidgetBackground()
        .cornerRadius(R.dimen.appwidget_background_radius)
