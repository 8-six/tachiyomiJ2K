package eu.kanade.tachiyomi.core.ui.components

import android.app.Activity
import androidx.compose.runtime.compositionLocalOf
import androidx.window.layout.DisplayFeature
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * The strip of the window a vertical fold or hinge takes, from [left] to [right] in window pixels. It is empty for a
 * half-opened screen, whose two halves meet at the crease.
 */
data class FoldArea(
    val left: Int,
    val right: Int,
)

/** The fold content beside each other keeps clear of; null on a flat or unfolded screen. */
@Suppress("CompositionLocalAllowlist", "ComposeCompositionLocalUsage") // Only the activity sees the window's folds.
val LocalFoldArea = compositionLocalOf<FoldArea?> { null }

/** The fold of [activity]'s window, as the screen is folded and unfolded. */
fun foldAreas(activity: Activity): Flow<FoldArea?> =
    WindowInfoTracker
        .getOrCreate(activity)
        .windowLayoutInfo(activity)
        .map { info -> info.displayFeatures.foldArea() }

/**
 * A separating hinge or a half-opened fold that runs from top to bottom. A horizontal one crosses lists that scroll
 * and pages drawn at full height, which stay as they are.
 */
internal fun List<DisplayFeature>.foldArea(): FoldArea? =
    filterIsInstance<FoldingFeature>()
        .firstOrNull { fold -> fold.isSeparating && fold.orientation == FoldingFeature.Orientation.VERTICAL }
        ?.let { fold -> FoldArea(left = fold.bounds.left, right = fold.bounds.right) }
