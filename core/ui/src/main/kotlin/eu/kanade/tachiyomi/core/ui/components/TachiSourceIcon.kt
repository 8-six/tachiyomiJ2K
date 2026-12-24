package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private val DefaultSize = 40.dp

/**
 * A source's or extension's icon from [url]. While it loads or without one it shows [fallback], or else the first
 * letter of [name].
 */
@Composable
fun TachiSourceIcon(
    name: String?,
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp = DefaultSize,
    fallback: Painter? = null,
) {
    var isLoaded by remember(url) { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .size(size)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!isLoaded) {
            if (fallback != null) {
                Icon(
                    painter = fallback,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(TachiTokens.Icon),
                )
            } else {
                Text(
                    text = name.orEmpty().take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (url != null) {
            AsyncImage(
                model = url,
                contentDescription = null,
                onSuccess = { isLoaded = true },
                modifier = Modifier.size(size),
            )
        }
    }
}
