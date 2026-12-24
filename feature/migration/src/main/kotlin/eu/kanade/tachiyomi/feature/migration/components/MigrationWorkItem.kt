package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover

// J2K's `manga_list_item` cover: a 40dp avatar.
private val CoverSize = 40.dp

/** One library work of the picked source with its cover; a tap opens its migration, as J2K's `MangaHolder` does. */
@Composable
internal fun MigrationWorkItem(
    work: MigrationLibraryWork,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        leadingContent = { WorkCover(model = sourceCover(sourceId = work.key.sourceId, url = work.coverUrl)) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text = work.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

// The title beside it names the work, so the cover is decorative.
@Composable
private fun WorkCover(model: Any?) {
    val shape = MaterialTheme.shapes.small

    if (model != null) {
        CoverImage(model = model, contentDescription = null, shape = shape, modifier = Modifier.size(CoverSize))
    } else {
        Box(
            modifier =
                Modifier
                    .size(CoverSize)
                    .clip(shape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
        )
    }
}
