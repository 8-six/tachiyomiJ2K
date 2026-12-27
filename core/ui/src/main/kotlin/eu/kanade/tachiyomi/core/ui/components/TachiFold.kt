package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.ui.R

private const val ARROW_EXPANDED_DEGREES = 180f

/** A press that opens and closes what follows, and says to a screen reader which of the two it is. */
@Composable
fun Modifier.tachiFold(
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
): Modifier {
    val state = stringResource(if (isExpanded) R.string.settings_menu_expanded else R.string.settings_menu_collapsed)

    return clickable(role = Role.Button) { onExpandedChange(!isExpanded) }.semantics {
        stateDescription = state

        if (isExpanded) {
            collapse {
                onExpandedChange(false)
                true
            }
        } else {
            expand {
                onExpandedChange(true)
                true
            }
        }
    }
}

/** The arrow at the end of a [tachiFold], which turns as it opens. */
@Composable
internal fun FoldArrow(
    isExpanded: Boolean,
    modifier: Modifier = Modifier,
) {
    val turn by animateFloatAsState(
        targetValue = if (isExpanded) ARROW_EXPANDED_DEGREES else 0f,
        animationSpec = if (LocalReduceMotion.current) snap() else MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "fold arrow",
    )

    Icon(
        imageVector = Icons.Default.KeyboardArrowDown,
        contentDescription = null,
        modifier = modifier.rotate(turn),
        tint = if (isExpanded) MaterialTheme.colorScheme.primary else LocalContentColor.current,
    )
}
