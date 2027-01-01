package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiAppearance
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeCorners
import eu.kanade.tachiyomi.core.designsystem.theme.scaled

private val FloatingPanelCorner = 28.dp
val FloatingPanelPadding = 8.dp
val FloatingPanelMaxWidth = 480.dp

private val InnerCorner = 6.dp
private val GroupGap = 2.dp
private val ActionHeight = 52.dp
private val MenuGap = 12.dp
private val ActionIcon = 20.dp
private const val DISABLED_ALPHA = 0.38f

/**
 * Actions of equal weight as one connected button group, each named under its icon. A cell whose action gives way to
 * another keeps its place and swaps what it shows, so keep the number of [actions] as they change.
 */
@Suppress("UnstableCollections") // The cells are built with the bar that holds them.
@Composable
fun ConnectedActions(
    actions: List<ConnectedAction>,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.secondaryContainer,
) {
    val corners = LocalTachiAppearance.current.corners

    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        actions.forEachIndexed { index, action ->
            ActionCell(
                action = action,
                color = if (action.isActive) MaterialTheme.colorScheme.secondaryContainer else color,
                shape = connectedActionShape(index = index, count = actions.size, corners = corners),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

/**
 * The shape of one cell in a connected group; its outer corners follow the floating panel's base corner, the panel
 * padding further out, both scaled by the theme's corner style.
 */
internal fun connectedActionShape(
    index: Int,
    count: Int,
    corners: ThemeCorners,
): RoundedCornerShape {
    val group = (FloatingPanelCorner * corners.scale - FloatingPanelPadding).coerceAtLeast(0.dp)
    val inner = InnerCorner * corners.scale
    val start = if (index == 0) group else inner
    val end = if (index == count - 1) group else inner

    return RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start)
}

@Composable
private fun ActionCell(
    action: ConnectedAction,
    color: Color,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val isShortened = action.description != action.label

    TachiTooltip(label = action.description, modifier = modifier) {
        // Clear of the cell, which has the color of the menu.
        Box(modifier = Modifier.fillMaxWidth().offset(y = -scaled(MenuGap))) { action.menu() }

        Surface(
            onClick = action.onClick,
            enabled = action.isEnabled,
            shape = shape,
            color = color,
            modifier =
                Modifier
                    .heightIn(min = ActionHeight)
                    .fillMaxWidth()
                    .alpha(if (action.isEnabled || action.isLoading) 1f else DISABLED_ALPHA)
                    .semantics {
                        role = Role.Button

                        if (isShortened) contentDescription = action.description
                    },
        ) {
            // The same cell takes another action as the picks change.
            TachiSwap(target = action, contentKey = { it.label to it.isLoading }) { shown ->
                ActionFace(action = shown, isShortened = isShortened)
            }
        }
    }
}

@Composable
private fun ActionFace(
    action: ConnectedAction,
    isShortened: Boolean,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(space = 2.dp, alignment = Alignment.CenterVertically),
        modifier = Modifier.padding(horizontal = 2.dp, vertical = scaled(6.dp)),
    ) {
        ActionSign(action)
        Text(
            text = action.label,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = if (isShortened) Modifier.clearAndSetSemantics {} else Modifier,
        )
    }
}

@Composable
private fun ActionSign(action: ConnectedAction) {
    if (action.isLoading) {
        TachiLoadingIndicator(modifier = Modifier.size(ActionIcon))
    } else {
        Icon(painter = action.icon, contentDescription = null, modifier = Modifier.size(ActionIcon))
    }
}
