package eu.kanade.tachiyomi.feature.migration.components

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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.migration.R

const val MIGRATION_GENERIC_ICON_TAG = "migration_generic_icon"

private val IconSize = 40.dp

/**
 * The source's icon, as J2K's `SourceHolder` shows it, or the first letter of [name] while it loads or without one. A
 * null [name] draws the generic extension icon.
 */
@Composable
internal fun MigrationSourceIcon(
    name: String?,
    url: String?,
    modifier: Modifier = Modifier,
) {
    var isLoaded by remember(url) { mutableStateOf(false) }

    Box(
        modifier =
            modifier
                .size(IconSize)
                .clip(MaterialTheme.shapes.small)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        if (!isLoaded && name == null) {
            Icon(
                imageVector = ImageVector.vectorResource(R.drawable.ic_migration_source_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(TachiTokens.Icon).testTag(MIGRATION_GENERIC_ICON_TAG),
            )
        } else if (!isLoaded && name != null) {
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
                modifier = Modifier.size(IconSize),
            )
        }
    }
}
