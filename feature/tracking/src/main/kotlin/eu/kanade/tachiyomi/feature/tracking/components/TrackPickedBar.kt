package eu.kanade.tachiyomi.feature.tracking.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiButtonPair
import eu.kanade.tachiyomi.core.ui.components.TachiPairButton
import eu.kanade.tachiyomi.feature.tracking.R

/** How to track the picked result, named by [label]: in private where the tracker can, or for all to see. */
@Composable
internal fun TrackPickedBar(
    label: String,
    isPrivateSupported: Boolean,
    onTrack: (isPrivate: Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val track = stringResource(R.string.tracking_track)

    Column(
        modifier = modifier.padding(horizontal = scaled(16.dp), vertical = scaled(8.dp)),
        verticalArrangement = Arrangement.spacedBy(scaled(8.dp)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = scaled(8.dp)),
        )

        if (isPrivateSupported) {
            TachiButtonPair(
                other =
                    TachiPairButton(
                        label = stringResource(R.string.tracking_track_privately),
                        icon = painterResource(R.drawable.ic_lock_24dp),
                        onClick = { onTrack(true) },
                    ),
                main =
                    TachiPairButton(
                        label = track,
                        icon = rememberVectorPainter(Icons.Filled.Check),
                        onClick = { onTrack(false) },
                    ),
            )
        } else {
            TachiButton(text = track, onClick = { onTrack(false) }, modifier = Modifier.fillMaxWidth())
        }
    }
}
