package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import eu.kanade.tachiyomi.feature.reader.manga.state.PageSide

/** How one item draws its page: which half of a wide page, cropped borders, scale, start side and colour filter. */
internal data class PageDrawing(
    val contentScale: ContentScale,
    val alignment: Alignment = Alignment.Center,
    val side: PageSide? = null,
    val isBorderCropped: Boolean = false,
    val colorFilter: ColorFilter? = null,
)
