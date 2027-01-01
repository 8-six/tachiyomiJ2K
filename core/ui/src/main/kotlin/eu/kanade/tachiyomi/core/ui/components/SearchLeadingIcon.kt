package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R

private const val QUARTER_TURN = 90f
private const val HIDDEN_SCALE = 0.5f

/**
 * What opens and leaves the search of a main tab: the magnifier, and the back arrow in its place while the search
 * [isActive]. It is one button, and the two icons turn into each other: one turns away as the other turns in.
 */
@Composable
fun SearchLeadingIcon(
    isActive: Boolean,
    onClose: () -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    onLongClick: (() -> Unit)? = null,
) {
    val label = stringResource(if (isActive) R.string.ui_close_search else R.string.ui_search)
    val longClick = onLongClick.takeUnless { isActive }
    val motion = MaterialTheme.motionScheme
    val turn = iconProgress(isActive = isActive, spec = motion.defaultSpatialSpec())
    val fade = iconProgress(isActive = isActive, spec = motion.defaultEffectsSpec())

    TachiTooltip(label = label, modifier = modifier, isEnabled = longClick == null) {
        Box(
            modifier =
                Modifier
                    .semantics { contentDescription = label }
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = if (isActive) onClose else onOpen,
                        onLongClick = longClick,
                        role = Role.Button,
                        onClickLabel = label,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            TurningIcon(icon = Icons.Default.Search, angle = QUARTER_TURN, turn = { turn.value }, fade = { fade.value })
            TurningIcon(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                angle = -QUARTER_TURN,
                turn = { 1f - turn.value },
                fade = { 1f - fade.value },
            )
        }
    }
}

// 0 with the magnifier on screen and 1 with the arrow.
@Composable
private fun iconProgress(
    isActive: Boolean,
    spec: FiniteAnimationSpec<Float>,
): State<Float> =
    animateFloatAsState(
        targetValue = if (isActive) 1f else 0f,
        animationSpec = if (LocalReduceMotion.current) snap() else spec,
        label = "search icon",
    )

// At 0 the icon is whole; on the way to 1 it turns by [angle], shrinks and fades.
@Composable
private fun TurningIcon(
    icon: ImageVector,
    angle: Float,
    turn: () -> Float,
    fade: () -> Float,
) {
    Icon(
        imageVector = icon,
        contentDescription = null,
        modifier =
            Modifier.size(TachiTokens.Icon).graphicsLayer {
                val scale = 1f - (1f - HIDDEN_SCALE) * turn()

                rotationZ = angle * turn()
                scaleX = scale
                scaleY = scale
                alpha = (1f - fade()).coerceIn(minimumValue = 0f, maximumValue = 1f)
            },
    )
}
