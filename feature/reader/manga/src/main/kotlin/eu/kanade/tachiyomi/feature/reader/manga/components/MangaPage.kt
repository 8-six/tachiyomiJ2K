package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.feature.reader.manga.state.ContentBounds

/**
 * One page, or J2K's loading spinner until there is [art] to draw, which then fades in. A half or a cropped page draws
 * a region of the decoded bitmap, so neither keeps a second copy of the page in memory.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun MangaPage(
    art: PageArt?,
    contentDescription: String,
    drawing: PageDrawing,
    modifier: Modifier = Modifier,
) {
    val isReduced = LocalReduceMotion.current
    // A page that is ready when it comes into view is simply there.
    val alpha = remember { Animatable(if (art == null) 0f else 1f) }
    val spec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()

    LaunchedEffect(art == null) {
        if (art == null || isReduced) alpha.snapTo(if (art == null) 0f else 1f) else alpha.animateTo(1f, spec)
    }

    if (art == null) {
        Box(
            modifier = modifier.semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            TachiLoadingIndicator()
        }
    } else {
        val painter = remember(art, drawing.side) { art.image.regionPainter(art.region(drawing.side)) }

        Image(
            painter = painter,
            contentDescription = contentDescription,
            modifier = modifier.graphicsLayer { this.alpha = alpha.value },
            alignment = drawing.alignment,
            contentScale = drawing.contentScale,
            colorFilter = drawing.colorFilter,
        )
    }
}

private fun ImageBitmap.regionPainter(region: ContentBounds): BitmapPainter =
    BitmapPainter(
        image = this,
        srcOffset = IntOffset(x = region.left, y = region.top),
        srcSize = IntSize(width = region.width, height = region.height),
    )
