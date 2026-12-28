package eu.kanade.tachiyomi.ui.main.components

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.ui.main.MainDestination

/** What a long press on [destination]'s navigation item does in J2K, or null where it does nothing. */
@Composable
@ReadOnlyComposable
internal fun longPressLabel(destination: MainDestination): String? =
    when {
        destination == MainDestination.RECENTS -> stringResource(R.string.open_download_queue)
        destination == MainDestination.BROWSE -> stringResource(R.string.open_extensions)
        destination == MainDestination.EXTENSIONS || destination == MainDestination.SETTINGS -> null
        else -> stringResource(R.string.update_library)
    }

/** The presses of a rail item. Without a [longPressLabel] there is no long press. */
internal fun Modifier.navigationItemPress(
    isSelected: Boolean,
    longPressLabel: String?,
    onLongPress: () -> Unit,
    onClick: () -> Unit,
): Modifier =
    semantics { selected = isSelected }
        .combinedClickable(
            role = Role.Tab,
            onLongClickLabel = longPressLabel,
            onLongClick = onLongPress.takeIf { longPressLabel != null },
            onClick = onClick,
        )

/** The presses of a bottom bar item, which draws them itself from [interactionSource]. */
internal fun Modifier.navigationItemPress(
    isSelected: Boolean,
    longPressLabel: String?,
    interactionSource: MutableInteractionSource,
    onLongPress: () -> Unit,
    onClick: () -> Unit,
): Modifier =
    semantics { selected = isSelected }
        .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Tab,
            onLongClickLabel = longPressLabel,
            onLongClick = onLongPress.takeIf { longPressLabel != null },
            onClick = onClick,
        )
