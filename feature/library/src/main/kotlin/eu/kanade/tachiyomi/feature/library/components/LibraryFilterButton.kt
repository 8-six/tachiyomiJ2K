package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * The filter button beside the search card; it takes the primary color while a filter is on, and a
 * long press clears the filters, as J2K's filter button does.
 */
@Composable
internal fun LibraryFilterButton(
    isActive: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
) {
    val tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    val label = stringResource(UiR.string.ui_filter)
    val clearLabel = stringResource(R.string.library_clear_filters)

    TachiTooltip(label = label, isEnabled = onLongClick == null) {
        Box(
            modifier =
                Modifier
                    .size(TachiTokens.TouchTarget)
                    .clip(CircleShape)
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                        onLongClickLabel = clearLabel.takeIf { onLongClick != null },
                        role = Role.Button,
                        onClickLabel = label,
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_filter_list_24dp),
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        }
    }
}
