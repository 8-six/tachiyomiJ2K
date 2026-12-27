package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.feature.tracking.state.TrackerItem

internal val TrackerLogoSize = 32.dp
private val LinkedLogoSize = 40.dp
private val LogoGap = 12.dp

/** Where the rows of the tracking sheet start and end inside their card. */
internal val TrackerRowEdge = 16.dp

/** A tracker's logo and name over a [second] line: what the sheet's rows open with. */
@Composable
internal fun TrackerIdentity(
    item: TrackerItem,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
    second: @Composable () -> Unit,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .heightIn(min = spacing.rowHeight)
                .padding(horizontal = spacing.scaled(TrackerRowEdge), vertical = spacing.small),
        horizontalArrangement = Arrangement.spacedBy(spacing.scaled(LogoGap)),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        TrackerLogo(
            syncId = item.syncId,
            size = if (item.isLinked) LinkedLogoSize else TrackerLogoSize,
            isBusy = isBusy,
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            second()
        }
    }
}
