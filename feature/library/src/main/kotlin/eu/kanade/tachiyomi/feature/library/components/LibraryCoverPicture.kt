package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.ui.cover.rememberCoverRequest
import eu.kanade.tachiyomi.core.ui.cover.underCover
import eu.kanade.tachiyomi.feature.library.state.LibraryEntryItem

private const val BEHIND_TITLE_LINES = 3
private val BehindTitlePadding = 4.dp

/** The cover's picture, over the title that stands in for it while it loads or when there is none. */
@Composable
internal fun BoxScope.LibraryCoverPicture(
    entry: LibraryEntryItem,
    shape: Shape,
    isBehindTitleShown: Boolean,
    coverOrigin: String?,
) {
    val cover = coverModel(entry)
    var isCoverDrawn by remember(cover) { mutableStateOf(false) }

    if (isBehindTitleShown) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = BEHIND_TITLE_LINES,
            overflow = TextOverflow.Ellipsis,
            modifier =
                Modifier
                    .align(Alignment.Center)
                    .padding(BehindTitlePadding)
                    .underCover { isCoverDrawn },
        )
    }

    if (cover == null) return

    // Coil takes the size to decode from the first layout, so a resized grid asks again.
    key(LocalCoverSizeKey.current) {
        AsyncImage(
            model = rememberCoverRequest(cover),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            onSuccess = { isCoverDrawn = true },
            modifier =
                Modifier
                    .movingLibraryCover(key = entry.key, origin = coverOrigin, shape = shape)
                    .fillMaxSize(),
        )
    }
}
