package eu.kanade.tachiyomi.feature.library.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.LibraryUiState

private val BarHeight = 48.dp
private val BarShape = RoundedCornerShape(24.dp)
private val CountPadding = 4.dp

/**
 * J2K's selection mode in the search card's place: close, the count, select all and invert, then
 * the bulk [actions]. Back ends the selection, as the close button does.
 */
@Suppress("LongParameterList") // The count and each selection action are separate stable inputs.
@Composable
internal fun LibrarySelectionBar(
    count: Int,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onInvert: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    BackHandler(onBack = onClose)

    Surface(
        modifier = modifier.heightIn(min = BarHeight),
        shape = BarShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(R.string.library_selection_close),
                onClick = onClose,
            )

            Text(
                text = pluralStringResource(R.plurals.library_selected_count, count, count),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier =
                    Modifier
                        .weight(1f)
                        .padding(horizontal = CountPadding)
                        .semantics { liveRegion = LiveRegionMode.Polite },
            )

            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_select_all_24dp),
                contentDescription = stringResource(R.string.library_select_all),
                onClick = onSelectAll,
            )
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_flip_to_back_24dp),
                contentDescription = stringResource(R.string.library_select_inverse),
                onClick = onInvert,
            )
            actions()
        }
    }
}

// J2K's selection mode replaces the search card while entries are picked.
internal fun LibraryUiState.librarySelectionBar(onEvent: (LibraryEvent) -> Unit): (@Composable (Modifier) -> Unit)? =
    if (isSelecting) {
        { barModifier ->
            LibrarySelectionBar(
                count = selectedKeys.size,
                onClose = { onEvent(LibraryEvent.SelectionCleared) },
                onSelectAll = { onEvent(LibraryEvent.AllSelected) },
                onInvert = { onEvent(LibraryEvent.SelectionInverted) },
                modifier = barModifier,
            )
        }
    } else {
        null
    }

@Preview(widthDp = 360)
@Composable
private fun LibrarySelectionBarPreview() {
    TachiTheme(dynamicColor = false) {
        LibrarySelectionBar(count = 3, onClose = {}, onSelectAll = {}, onInvert = {})
    }
}
