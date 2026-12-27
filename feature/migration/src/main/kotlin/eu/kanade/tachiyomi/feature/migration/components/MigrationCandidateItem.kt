package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.selection.selectable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import eu.kanade.tachiyomi.core.ui.components.TachiWorkRow
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationCandidateRow

/** A work to migrate to, by its cover, title and what tells it from the others. */
@Suppress("LongParameterList") // The work, whether it is the one in use, its tap and its place.
@Composable
internal fun MigrationCandidateItem(
    row: MigrationCandidateRow,
    isPicked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val chapters = counted(id = R.plurals.migration_candidate_chapters, count = row.chapterCount)
    val details = listOfNotNull(row.sourceName, chapters, row.author).joinToString(separator = " · ")

    TachiWorkRow(
        title = row.title,
        cover = {
            CoverImage(
                model = sourceCover(sourceId = row.key.sourceId, url = row.coverUrl),
                contentDescription = null,
                shape = MaterialTheme.shapes.small,
            )
        },
        supportingContent = details.ifEmpty { null }?.let { text -> { Text(text) } },
        trailingContent =
            if (isPicked) {
                {
                    Icon(
                        imageVector = Icons.Filled.Check,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            } else {
                null
            },
        modifier =
            modifier.selectable(
                selected = isPicked,
                enabled = isEnabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
    )
}
