package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R

// State layout exposes title, message, retry label and icon together.

/**
 * A failure with an optional retry; [retryModifier] adjusts that button, and [secondaryAction] goes under it, as the
 * WebView that can fix the failure. [messageMaxLines] caps the message with an ellipsis so the actions stay on screen.
 */
@Suppress("LongParameterList")
@Composable
fun ErrorState(
    title: String,
    modifier: Modifier = Modifier,
    retryModifier: Modifier = Modifier,
    message: String? = null,
    messageMaxLines: Int? = null,
    retryLabel: String? = null,
    onRetry: (() -> Unit)? = null,
    icon: ImageVector = Icons.Default.Warning,
    secondaryAction: (@Composable () -> Unit)? = null,
) {
    val spacing = LocalTachiSpacing.current
    val buttonLabel = retryLabel ?: stringResource(R.string.ui_retry)

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = spacing.medium, vertical = spacing.large),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(spacing.small),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(TachiTokens.Icon * 2),
        )

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )

        if (message != null) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = messageMaxLines ?: Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (onRetry != null) {
            TachiButton(text = buttonLabel, onClick = onRetry, modifier = retryModifier)
        }

        secondaryAction?.invoke()
    }
}
