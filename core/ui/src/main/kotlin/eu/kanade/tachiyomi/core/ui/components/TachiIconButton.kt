package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TachiIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val button = @Composable {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(LocalTachiSpacing.current.control),
            enabled = enabled,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }

    // The caller's modifier goes on the outermost node, or the parent never reads its alignment or weight: TooltipBox
    // does not hand its own modifier to the outer layout.
    Box(modifier = modifier, propagateMinConstraints = true) {
        // A long press names the action, as the Material guidelines ask of every icon-only button.
        if (contentDescription == null) {
            button()
        } else {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(contentDescription) } },
                state = rememberTooltipState(),
                content = button,
            )
        }
    }
}
