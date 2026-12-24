package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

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

    if (contentDescription == null) {
        Box(modifier = modifier, propagateMinConstraints = true) { button() }
    } else {
        TachiTooltip(label = contentDescription, modifier = modifier, content = button)
    }
}
