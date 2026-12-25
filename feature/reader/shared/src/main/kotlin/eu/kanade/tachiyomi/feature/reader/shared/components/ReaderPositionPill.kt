package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing

private const val PILL_ALPHA = 0.95f

/** J2K's page number at the bottom while the chrome is hidden: the page, or the percent of a scrolled text. */
@Composable
fun ReaderPositionPill(
    text: String,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface.copy(alpha = PILL_ALPHA),
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.extraSmall),
            style = MaterialTheme.typography.labelLarge,
        )
    }
}
