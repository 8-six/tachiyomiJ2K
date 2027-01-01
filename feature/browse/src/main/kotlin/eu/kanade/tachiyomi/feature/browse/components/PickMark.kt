package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCoverLabel
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionMark
import eu.kanade.tachiyomi.core.ui.components.coverBadgeOverhang
import eu.kanade.tachiyomi.feature.browse.R

private val MarkPadding = 4.dp
private val PickedOutline = 3.dp

/** Over a result's cover: a frame and the shared selection mark once it is picked, or why it cannot be: it is merged
 * or [isBase]. */
@Composable
internal fun BoxScope.PickMark(
    isPicked: Boolean,
    isMerged: Boolean,
    isBase: Boolean = false,
) {
    val colors = MaterialTheme.colorScheme

    if (isPicked) {
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(scaled(TilePadding))
                    .fillMaxWidth()
                    .aspectRatio(COVER_ASPECT)
                    .border(width = PickedOutline, color = colors.primary, shape = MaterialTheme.shapes.medium),
        )
        TachiSelectionMark(modifier = Modifier.align(Alignment.TopEnd).padding(scaled(TilePadding) + MarkPadding))
    } else if (isMerged) {
        TachiCoverLabel(
            text = stringResource(if (isBase) R.string.global_search_merge_base else R.string.global_search_merged),
            modifier = Modifier.align(Alignment.TopStart).padding(scaled(TilePadding)).coverBadgeOverhang(),
        )
    }
}
