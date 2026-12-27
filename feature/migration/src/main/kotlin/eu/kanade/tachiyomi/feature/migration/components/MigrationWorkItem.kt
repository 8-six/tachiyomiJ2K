package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.ui.components.TachiWorkRow
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover

/** One library work of the picked source with its cover; a tap opens its migration, as J2K's `MangaHolder` does. */
@Composable
internal fun MigrationWorkItem(
    work: MigrationLibraryWork,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiWorkRow(
        title = work.title,
        cover = {
            CoverImage(
                model = sourceCover(sourceId = work.key.sourceId, url = work.coverUrl),
                contentDescription = null,
                shape = MaterialTheme.shapes.small,
            )
        },
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    )
}
