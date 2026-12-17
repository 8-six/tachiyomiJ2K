package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage

private val IconSize = 40.dp
private val IconShape = RoundedCornerShape(8.dp)

/** The extension's icon from [url], or the first letter of [name] while it loads or when there is none. */
@Composable
internal fun ExtensionIcon(
    name: String,
    url: String?,
    modifier: Modifier = Modifier,
    size: Dp = IconSize,
) {
    var isLoaded by remember(url) { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .size(size)
                .clip(IconShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!isLoaded) {
            Text(
                text = name.take(1).uppercase(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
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
