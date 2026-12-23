package eu.kanade.tachiyomi.feature.manga.components

import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.screens.EntryBarHeight
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's action mode over the chapter list: close, the count, select all and invert. Back ends the selection, as the
 * close button does. A novel adds "Export as EPUB" while [onExportEpub] is set.
 */
@Suppress("LongParameterList") // One input per optional bar action.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntrySelectionBar(
    count: Int,
    onEvent: (EntrySelectionEvent) -> Unit,
    modifier: Modifier = Modifier,
    onExportEpub: (() -> Unit)? = null,
    rangeHint: Int? = null,
    /** The menu of the one picked chapter. */
    chapterMenu: (@Composable () -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme

    BackHandler { onEvent(EntrySelectionEvent.Cleared) }

    TopAppBar(
        modifier = modifier,
        expandedHeight = EntryBarHeight,
        navigationIcon = {
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.entry_selection_close),
                onClick = { onEvent(EntrySelectionEvent.Cleared) },
            )
        },
        title = {
            Text(
                text =
                    if (rangeHint != null) {
                        stringResource(rangeHint)
                    } else {
                        pluralStringResource(R.plurals.entry_selected_count, count, count)
                    },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        },
        actions = {
            onExportEpub?.let { onClick ->
                IconButton(onClick = onClick) {
                    Icon(
                        painter = painterResource(UiR.drawable.ic_book_24dp),
                        contentDescription = stringResource(R.string.entry_export_epub),
                    )
                }
            }

            IconButton(onClick = { onEvent(EntrySelectionEvent.AllSelected) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_select_all_24dp),
                    contentDescription = stringResource(R.string.entry_select_all),
                )
            }

            IconButton(onClick = { onEvent(EntrySelectionEvent.Inverted) }) {
                Icon(
                    painter = painterResource(R.drawable.ic_flip_to_back_24dp),
                    contentDescription = stringResource(R.string.entry_select_inverse),
                )
            }

            chapterMenu?.invoke()
        },
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = colors.secondaryContainer,
                navigationIconContentColor = colors.onSecondaryContainer,
                titleContentColor = colors.onSecondaryContainer,
                actionIconContentColor = colors.onSecondaryContainer,
            ),
    )
}
