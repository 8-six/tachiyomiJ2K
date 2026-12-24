package eu.kanade.tachiyomi.appwidget

import android.app.Application
import android.graphics.Bitmap
import android.os.Build
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.request.transformations
import coil3.size.Precision
import coil3.size.Scale
import coil3.toBitmap
import coil3.transform.RoundedCornersTransformation
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.data.recents.RecentsRepository
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import kotlinx.coroutines.flow.first

/** Reads the updates the widget shows and decodes their covers at the widget's cover size. */
@Inject
class UpdatesWidgetLoader(
    private val application: Application,
    private val recents: RecentsRepository,
    private val preferences: Preferences,
) {
    suspend fun load(maxCells: Int): UpdatesWidgetData {
        if (preferences.useBiometrics().get()) return UpdatesWidgetData(UpdatesWidgetState.Locked)

        val cellCount = maxCells.coerceAtMost(maxCoversForMemoryBudget())
        // The list holds a row per new chapter, so a few rows per cell leave room for works with several.
        val updates = recents.updatesStream(limit = cellCount * UPDATE_ROWS_PER_CELL).first()
        val state = updatesWidgetState(isLocked = false, updates = updates, maxCells = cellCount)
        val cells = (state as? UpdatesWidgetState.Covers)?.cells.orEmpty()
        val covers = cells.mapNotNull { cell -> cover(cell)?.let { bitmap -> cell.key to bitmap } }.toMap()

        return UpdatesWidgetData(state = state, covers = covers)
    }

    private suspend fun cover(cell: UpdatesWidgetCell): Bitmap? {
        val url = cell.coverUrl?.takeIf(String::isNotBlank) ?: return null
        val metrics = application.resources.displayMetrics
        val builder =
            ImageRequest
                .Builder(application)
                .data(sourceCover(sourceId = cell.key.sourceId, url = url))
                .size(width = (COVER_WIDTH_DP * metrics.density).toInt(), height = coverHeightPx())
                .scale(Scale.FILL)
                .precision(Precision.EXACT)
                // Widget bitmaps are copied into the launcher, so the cache would only hold a second copy.
                .memoryCachePolicy(CachePolicy.DISABLED)
                .allowHardware(false)

        // Android 12 and later round the image views of a widget; older launchers need the corners in the bitmap.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
            val radius = application.resources.getDimension(R.dimen.appwidget_inner_radius)

            builder.transformations(RoundedCornersTransformation(radius))
        }

        val result = application.imageLoader.execute(builder.build()) as? SuccessResult

        return result?.run { image.toBitmap() }
    }

    private fun coverHeightPx(): Int = (COVER_HEIGHT_DP * application.resources.displayMetrics.density).toInt()

    // The launcher throws past its own bitmap ceiling (about 13 MB on some devices) instead of drawing less, so the
    // decoded covers keep well under it at any density, as J2K does.
    private fun maxCoversForMemoryBudget(): Int {
        val density = application.resources.displayMetrics.density
        val bytesPerCover = (COVER_WIDTH_DP * density).toLong() * (COVER_HEIGHT_DP * density).toLong() * BYTES_PER_PIXEL

        return (MAX_COVER_BITMAP_BYTES / bytesPerCover).toInt().coerceAtLeast(1)
    }

    companion object {
        const val COVER_WIDTH_DP = 58
        const val COVER_HEIGHT_DP = 87
        private const val UPDATE_ROWS_PER_CELL = 4
        private const val BYTES_PER_PIXEL = 4L
        private const val MAX_COVER_BITMAP_BYTES = 4L * 1024 * 1024
    }
}
