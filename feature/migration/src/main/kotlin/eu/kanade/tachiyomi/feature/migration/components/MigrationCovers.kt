package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationSide

@Suppress("ktlint:tachi:fixed-shape") // The two works to compare, not the covers of rows.
private val CoverWidth = 92.dp

private val CoverHeight = 138.dp
private val FrameGap = 3.dp
private val FrameWidth = 2.dp
private val ArrowCircle = 40.dp

/** The work as it is and the one it becomes, side by side. A null [destination] is still being looked for or chosen. */
@Composable
internal fun MigrationCovers(
    work: MigrationSide,
    destination: MigrationSide?,
    isSearching: Boolean,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = TachiTokens.CardMargin),
        verticalAlignment = Alignment.Top,
    ) {
        CoverColumn(
            title = sourceLabel(work),
            caption = stringResource(R.string.migration_compare_now),
            captionColor = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        ) {
            WorkCover(side = work, modifier = Modifier.padding(FrameWidth + FrameGap))
        }

        ArrowMark()

        if (destination == null) {
            CoverColumn(
                title =
                    stringResource(
                        if (isSearching) R.string.migration_status_searching else R.string.migration_to_choose,
                    ),
                caption = stringResource(R.string.migration_compare_new),
                captionColor = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            ) {
                EmptyCover(isSearching = isSearching, modifier = Modifier.padding(FrameWidth + FrameGap))
            }
        } else {
            val frame = BorderStroke(width = FrameWidth, color = MaterialTheme.colorScheme.primary)
            val shape = MaterialTheme.shapes.large
            val isSameTitle = destination.title.equals(other = work.title, ignoreCase = true)

            CoverColumn(
                title = sourceLabel(destination),
                // A match under another name is the user's to judge.
                caption = if (isSameTitle) stringResource(R.string.migration_compare_new) else destination.title,
                captionColor = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f),
            ) {
                WorkCover(side = destination, modifier = Modifier.border(frame, shape).padding(FrameWidth + FrameGap))
            }
        }
    }
}

@Suppress("LongParameterList") // The cover and the two lines under it.
@Composable
private fun CoverColumn(
    title: String,
    caption: String,
    captionColor: Color,
    modifier: Modifier = Modifier,
    cover: @Composable () -> Unit,
) {
    Column(
        modifier = modifier.semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        cover()
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = scaled(4.dp)),
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodySmall,
            color = captionColor,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun WorkCover(
    side: MigrationSide,
    modifier: Modifier = Modifier,
) {
    CoverImage(
        model = sourceCover(sourceId = side.key.sourceId, url = side.coverUrl),
        contentDescription = null,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.size(width = CoverWidth, height = CoverHeight),
    )
}

@Composable
private fun EmptyCover(
    isSearching: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier =
            modifier
                .size(width = CoverWidth, height = CoverHeight)
                .clip(MaterialTheme.shapes.medium)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (isSearching) {
            TachiLoadingIndicator()
        } else {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// As tall as a framed cover, so the arrow stays at its middle whatever the text under the covers.
@Composable
private fun ArrowMark() {
    Box(
        modifier = Modifier.height(CoverHeight + (FrameWidth + FrameGap) * 2),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .size(ArrowCircle)
                    .background(color = MaterialTheme.colorScheme.secondaryContainer, shape = CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
    }
}
