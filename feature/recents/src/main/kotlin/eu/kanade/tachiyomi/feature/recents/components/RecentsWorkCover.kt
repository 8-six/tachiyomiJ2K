package eu.kanade.tachiyomi.feature.recents.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.recents.RecentsWork
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover

@Suppress("ktlint:tachi:fixed-shape") // As tall as the two lines beside it, in the shape of a cover.
internal val RowCoverSize = DpSize(width = 34.dp, height = 48.dp)
private val OutlineWidth = 1.dp

@Composable
internal fun RecentsWorkCover(
    work: RecentsWork,
    isOutlined: Boolean,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
) {
    val shape = MaterialTheme.shapes.small
    val outline =
        if (isOutlined) Modifier.border(OutlineWidth, MaterialTheme.colorScheme.outlineVariant, shape) else Modifier

    CoverImage(
        model = sourceCover(sourceId = work.key.sourceId, url = work.coverUrl),
        contentDescription = contentDescription,
        shape = shape,
        modifier = modifier.size(RowCoverSize).then(outline),
    )
}
