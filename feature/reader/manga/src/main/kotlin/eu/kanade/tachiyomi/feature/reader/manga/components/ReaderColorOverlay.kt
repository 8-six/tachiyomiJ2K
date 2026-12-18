package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.dimAlpha
import eu.kanade.tachiyomi.feature.reader.manga.state.filterColor
import eu.kanade.tachiyomi.feature.reader.manga.state.pageColorMatrix

/**
 * J2K's colour filter and brightness overlays drawn over the viewer in its own draw pass: the filter blends with
 * what the pages drew, then the black dim for brightness below 0. No layer or bitmap copy is made.
 */
internal fun Modifier.readerColorOverlay(settings: MangaReaderSettings): Modifier {
    val filter = settings.filterColor()
    val dim = settings.dimAlpha()

    return if (filter == null && dim == 0f) {
        this
    } else {
        drawWithContent {
            drawContent()
            filter?.let { color -> drawRect(color = color, blendMode = settings.colorFilterMode.blendMode) }

            if (dim > 0f) drawRect(color = Color.Black.copy(alpha = dim))
        }
    }
}

internal fun MangaReaderSettings.pageColorFilter(): ColorFilter? = pageColorMatrix()?.let(ColorFilter::colorMatrix)
