package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip

/** The corner of a panel that floats over the page and holds [ConnectedActions]. */
internal val FloatingPanelCorner = 28.dp
internal val FloatingPanelPadding = 8.dp
internal val FloatingPanelMaxWidth = 480.dp

// The group's outer corners follow the panel's, which are the padding further out.
private val GroupCorner = FloatingPanelCorner - FloatingPanelPadding
private val InnerCorner = 6.dp
private val GroupGap = 2.dp
private val ActionHeight = 52.dp
private val ActionIcon = 20.dp

/** Actions of equal weight as one connected button group, each named under its icon. */
@Suppress("UnstableCollections") // The cells are built with the bar that holds them.
@Composable
internal fun ConnectedActions(
    actions: List<ConnectedAction>,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(GroupGap),
    ) {
        actions.forEachIndexed { index, action ->
            val start = if (index == 0) GroupCorner else InnerCorner
            val end = if (index == actions.lastIndex) GroupCorner else InnerCorner

            ActionCell(
                action = action,
                shape = RoundedCornerShape(topStart = start, topEnd = end, bottomEnd = end, bottomStart = start),
                modifier = Modifier.weight(1f).fillMaxHeight(),
            )
        }
    }
}

@Composable
private fun ActionCell(
    action: ConnectedAction,
    shape: Shape,
    modifier: Modifier = Modifier,
) {
    val isShortened = action.description != action.label

    TachiTooltip(label = action.description, modifier = modifier) {
        Surface(
            onClick = action.onClick,
            shape = shape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier =
                Modifier.heightIn(min = ActionHeight).fillMaxWidth().semantics {
                    role = Role.Button

                    if (isShortened) contentDescription = action.description
                },
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(space = 2.dp, alignment = Alignment.CenterVertically),
                modifier = Modifier.padding(horizontal = 2.dp, vertical = scaled(6.dp)),
            ) {
                Icon(painter = action.icon, contentDescription = null, modifier = Modifier.size(ActionIcon))
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = if (isShortened) Modifier.clearAndSetSemantics {} else Modifier,
                )
            }
        }
    }
}
