package eu.kanade.tachiyomi.feature.reader.manga.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale

/** One page, or J2K's loading spinner until its image is decoded. */
@Composable
internal fun MangaPage(
    image: ImageBitmap?,
    contentDescription: String,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
) {
    if (image == null) {
        Box(
            modifier = modifier.semantics { this.contentDescription = contentDescription },
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator()
        }
    } else {
        Image(
            bitmap = image,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
        )
    }
}

internal fun PageScale.contentScale(): ContentScale =
    when (this) {
        PageScale.FIT_SCREEN, PageScale.SMART_FIT -> ContentScale.Fit
        PageScale.STRETCH -> ContentScale.FillBounds
        PageScale.FIT_WIDTH -> ContentScale.FillWidth
        PageScale.FIT_HEIGHT -> ContentScale.FillHeight
        PageScale.ORIGINAL -> ContentScale.None
    }
