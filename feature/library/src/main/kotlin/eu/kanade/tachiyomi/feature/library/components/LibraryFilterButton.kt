package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

private val ButtonShapeSize = 40.dp

/**
 * Opens the row of filters, from an icon of the search card that stands on a shape while the row is open or a filter
 * is on. A long press clears the filters.
 */
@Suppress("LongMethod") // The shape, its colors and its presses.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun LibraryFilterButton(
    isActive: Boolean,
    isOpen: Boolean,
    onClick: () -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val onLongClick = onReset.takeIf { isActive }
    val colors = MaterialTheme.colorScheme
    val label = stringResource(UiR.string.ui_filter)
    val clearLabel = stringResource(R.string.library_clear_filters)
    val motion = MaterialTheme.motionScheme
    val ground by animateColorAsState(
        targetValue =
            when {
                isActive -> colors.primary
                isOpen -> colors.secondaryContainer
                else -> colors.secondaryContainer.copy(alpha = 0f)
            },
        animationSpec = motion.fastEffectsSpec(),
        label = "filter ground",
    )

    TachiTooltip(label = label, isEnabled = onLongClick == null) {
        Box(
            modifier =
                modifier
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .filterSemantics(isActive = isActive, isOpen = isOpen, onToggle = onClick)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = clearLabel.takeIf { onLongClick != null },
                        role = Role.Button,
                        onClickLabel = label,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier.size(ButtonShapeSize).background(ground, MaterialShapes.Cookie9Sided.toShape()),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_filter_list_24dp),
                    contentDescription = label,
                    tint =
                        when {
                            isActive -> colors.onPrimary
                            isOpen -> colors.onSecondaryContainer
                            else -> colors.onSurfaceVariant
                        },
                    modifier = Modifier.size(TachiTokens.Icon),
                )
            }
        }
    }
}

// TalkBack reads from the expand and collapse actions whether the row is open.
private fun Modifier.filterSemantics(
    isActive: Boolean,
    isOpen: Boolean,
    onToggle: () -> Unit,
): Modifier =
    semantics {
        val toggle = {
            onToggle()
            true
        }

        selected = isActive

        if (isOpen) collapse(action = toggle) else expand(action = toggle)
    }
