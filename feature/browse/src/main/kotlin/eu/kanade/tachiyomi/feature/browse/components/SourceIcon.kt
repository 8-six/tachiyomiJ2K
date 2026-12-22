package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.browse.R

private val IconSize = 36.dp
private val IconShape = RoundedCornerShape(8.dp)

/**
 * The source's icon from [url], or the first letter of [name] while it loads or when there is none. Local shows
 * J2K's local library icon.
 */
@Composable
internal fun SourceIcon(
    name: String,
    url: String?,
    isLocal: Boolean,
    modifier: Modifier = Modifier,
) {
    var isLoaded by remember(url) { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .size(IconSize)
                .clip(IconShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        when {
            isLocal -> {
                Icon(
                    painter = painterResource(R.drawable.ic_local_library_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(TachiTokens.Icon),
                )
            }

            !isLoaded -> {
                Text(
                    text = name.take(1).uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (url != null && !isLocal) {
            AsyncImage(
                model = url,
                contentDescription = null,
                onSuccess = { isLoaded = true },
                modifier = Modifier.size(IconSize),
            )
        }
    }
}
