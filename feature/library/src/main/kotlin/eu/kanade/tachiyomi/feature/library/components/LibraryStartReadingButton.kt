package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.transition.tachiSharedBounds
import eu.kanade.tachiyomi.feature.library.R

internal val StartReadingClearance = TachiTokens.TouchTarget
private val StartReadingSize = 36.dp

// J2K's play button on the cover: it opens the reader at the work's next unread chapter.
@Composable
internal fun BoxScope.StartReadingButton(
    isVisible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    transitionKey: String? = null,
) {
    // Most buttons never change while their tile is on screen; only one that does pays for a transition.
    val isShownFromStart = remember { isVisible }

    if (!remember { Latch() }.set(isNow = isVisible != isShownFromStart)) {
        if (isVisible) {
            PlayButton(
                onClick = onClick,
                transitionKey = transitionKey,
                modifier = modifier.align(Alignment.BottomEnd),
            )
        }

        return
    }

    val visibility = remember { MutableTransitionState(isShownFromStart) }

    visibility.targetState = isVisible

    AnimatedVisibility(
        visibleState = visibility,
        modifier = modifier.align(Alignment.BottomEnd),
        enter =
            scaleIn(MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeIn(MaterialTheme.motionScheme.fastEffectsSpec()),
        exit =
            scaleOut(MaterialTheme.motionScheme.fastSpatialSpec()) +
                fadeOut(MaterialTheme.motionScheme.fastEffectsSpec()),
    ) {
        PlayButton(onClick = onClick, transitionKey = transitionKey)
    }
}

@Composable
private fun PlayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    transitionKey: String? = null,
) {
    val shared = Modifier.tachiSharedBounds(transitionKey)

    Box(
        modifier = modifier.size(TachiTokens.TouchTarget).clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                shared
                    .size(StartReadingSize)
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.PlayArrow,
                contentDescription = stringResource(R.string.library_start_reading),
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}

internal fun startReadingAction(
    label: String,
    onStartReading: () -> Unit,
): CustomAccessibilityAction =
    CustomAccessibilityAction(label) {
        onStartReading()
        true
    }
