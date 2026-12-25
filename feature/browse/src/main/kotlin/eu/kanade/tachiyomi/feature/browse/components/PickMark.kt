package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.browse.R

private val TilePadding = 4.dp
private val MarkPadding = 4.dp
private val PickedOutline = 3.dp
private val CheckSize = 24.dp

/** Over a result's cover: a frame and a check once it is picked, or why it cannot be: it is merged or [isBase]. */
@Composable
internal fun BoxScope.PickMark(
    isPicked: Boolean,
    isMerged: Boolean,
    isBase: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme
    val corner = Modifier.align(Alignment.TopEnd).padding(TilePadding + MarkPadding)

    if (isPicked) {
        Box(
            modifier =
                Modifier
                    .matchParentSize()
                    .padding(TilePadding)
                    .border(width = PickedOutline, color = colors.primary, shape = MaterialTheme.shapes.medium),
        )
        Surface(modifier = corner, shape = MaterialTheme.shapes.extraLarge, color = colors.primary) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                modifier = Modifier.size(CheckSize).padding(MarkPadding),
            )
        }
    } else if (isMerged) {
        Surface(modifier = corner, shape = MaterialTheme.shapes.extraSmall, color = colors.primary) {
            Text(
                text = stringResource(if (isBase) R.string.global_search_merge_base else R.string.global_search_merged),
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.padding(horizontal = MarkPadding, vertical = 1.dp),
            )
        }
    }
}
