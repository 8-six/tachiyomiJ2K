package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiProgressRing
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.library.R

const val LIBRARY_UPDATE_BAR_TAG = "library_update_bar"

private val BarEdge = 16.dp
private val RingSize = 20.dp

/** The notice of the library update that runs now. [name] is the category it covers, or null for all of them. */
@Composable
internal fun LibraryUpdateBar(
    isVisible: Boolean,
    name: String?,
    onStop: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier,
        enter =
            slideInVertically(motion.defaultSpatialSpec()) { height -> height } + fadeIn(motion.defaultEffectsSpec()),
        exit = slideOutVertically(motion.fastSpatialSpec()) { height -> height } + fadeOut(motion.fastEffectsSpec()),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            shape = MaterialTheme.shapes.large,
            shadowElevation = 4.dp,
            modifier =
                Modifier
                    .widthIn(max = LibrarySurfaceMaxWidth)
                    .padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = LocalTachiSpacing.current.small)
                    .testTag(LIBRARY_UPDATE_BAR_TAG)
                    .semantics { liveRegion = LiveRegionMode.Polite },
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(scaled(BarEdge)),
                modifier = Modifier.fillMaxWidth().padding(start = scaled(BarEdge), end = scaled(BarEdge) / 2),
            ) {
                TachiProgressRing(modifier = Modifier.size(RingSize))
                Text(
                    text =
                        if (name == null) {
                            stringResource(R.string.library_updating)
                        } else {
                            stringResource(R.string.library_updating_named, name)
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                TachiTextButton(onClick = onStop) { Text(text = stringResource(R.string.library_update_stop)) }
            }
        }
    }
}
