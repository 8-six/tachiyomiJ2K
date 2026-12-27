package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCoverLabel
import eu.kanade.tachiyomi.core.ui.components.coverBadgeOverhang
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestion
import eu.kanade.tachiyomi.feature.manga.state.EntrySuggestionTarget
import eu.kanade.tachiyomi.feature.manga.state.WorkRelation

internal const val SUGGESTION_COVER_RATIO = 2f / 3f
private const val TITLE_LINES = 2
private const val IN_LIBRARY_ALPHA = 0.34f

/**
 * A suggested work as J2K's global search card: the cover, dimmed with an "In library" badge when the library holds
 * the work, the title, and for a related work how it relates.
 */
@Composable
internal fun SuggestionCard(
    item: EntrySuggestion,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val inLibrary = stringResource(R.string.entry_in_library)
    val relation = item.relation?.let { relation -> stringResource(relation.label()) }
    val description = listOfNotNull(item.title, relation, inLibrary.takeIf { item.isInLibrary }).joinToString()

    Box(modifier = modifier) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(MaterialTheme.shapes.medium)
                    .clickable(role = Role.Button, onClick = onClick)
                    .semantics(mergeDescendants = true) { contentDescription = description }
                    .padding(bottom = scaled(4.dp)),
        ) {
            CoverImage(
                model = item.coverModel,
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().aspectRatio(SUGGESTION_COVER_RATIO).alpha(item.coverAlpha()),
            )

            Text(
                text = item.title,
                style = MaterialTheme.typography.bodySmall,
                maxLines = TITLE_LINES,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = scaled(4.dp)),
            )

            if (relation != null) {
                Text(
                    text = relation,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Outside the clipped column, which would round it off; the column's description already says it.
        if (item.isInLibrary) {
            TachiCoverLabel(text = inLibrary, modifier = Modifier.coverBadgeOverhang().clearAndSetSemantics {})
        }
    }
}

private fun EntrySuggestion.coverAlpha(): Float = if (isInLibrary) IN_LIBRARY_ALPHA else 1f

internal fun WorkRelation.label(): Int =
    when (this) {
        WorkRelation.PREQUEL -> R.string.entry_relation_prequel
        WorkRelation.SEQUEL -> R.string.entry_relation_sequel
        WorkRelation.PARENT -> R.string.entry_relation_parent
        WorkRelation.SIDE_STORY -> R.string.entry_relation_side_story
        WorkRelation.SPIN_OFF -> R.string.entry_relation_spin_off
        WorkRelation.ALTERNATIVE -> R.string.entry_relation_alternative
        WorkRelation.ADAPTATION -> R.string.entry_relation_adaptation
        WorkRelation.OTHER -> R.string.entry_relation_other
    }

// A tracker's cover is on the tracker's host, which gets no headers of the work's source.
private val EntrySuggestion.coverModel: Any?
    get() =
        when (target) {
            is EntrySuggestionTarget.Work -> sourceCover(sourceId = target.key.sourceId, url = thumbnailUrl)
            is EntrySuggestionTarget.Tracker -> thumbnailUrl
        }
