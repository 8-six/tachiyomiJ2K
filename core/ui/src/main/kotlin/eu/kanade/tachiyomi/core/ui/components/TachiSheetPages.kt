package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.snap
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntSize

/**
 * The pages of a sheet, one at a time: they fade into each other in place, and the sheet slides to the height of the
 * new one. [pageOf] tells which page a [state] shows, and the page that leaves keeps the last state it had.
 */
@Composable
fun <T> TachiSheetPages(
    state: T,
    pageOf: (T) -> Any,
    modifier: Modifier = Modifier,
    content: @Composable (T) -> Unit,
) {
    val sizeSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val fade = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    // Only this box grows, so the pages do not move while they swap.
    Box(modifier = modifier.fillMaxWidth().animateContentSize(sizeSpec)) {
        AnimatedContent(
            targetState = state,
            contentKey = pageOf,
            transitionSpec = {
                fadeIn(fade) togetherWith fadeOut(fade) using SizeTransform(clip = false) { _, _ -> snap() }
            },
            label = "sheet page",
        ) { shown ->
            content(shown)
        }
    }
}
