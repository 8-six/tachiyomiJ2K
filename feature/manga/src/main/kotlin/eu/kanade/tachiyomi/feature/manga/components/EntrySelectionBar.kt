package eu.kanade.tachiyomi.feature.manga.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionBar
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

private val BarInset = 10.dp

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
    /** The list has left its start, so chapters would show around the bar. */
    isScrolled: Boolean = true,
    onExportEpub: (() -> Unit)? = null,
    rangeHint: Int? = null,
    /** The menu of the one picked chapter. */
    chapterMenu: (@Composable () -> Unit)? = null,
) {
    BackHandler { onEvent(EntrySelectionEvent.Cleared) }

    // The library's bar in the top bar's place. At the list's start the header's backdrop runs behind it, as behind the
    // top bar; past it, the surface keeps chapters from showing around it.
    val around = MaterialTheme.colorScheme.surface

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .background(if (isScrolled) around else around.copy(alpha = 0f))
                .windowInsetsPadding(TopAppBarDefaults.windowInsets)
                .padding(horizontal = BarInset),
    ) {
        TachiSelectionBar(
            count = count,
            label = { picked ->
                if (rangeHint != null) {
                    stringResource(rangeHint)
                } else {
                    pluralStringResource(id = R.plurals.entry_selected_count, count = picked, picked)
                }
            },
            closeDescription = stringResource(R.string.entry_selection_close),
            onClose = { onEvent(EntrySelectionEvent.Cleared) },
            modifier = Modifier.fillMaxWidth(),
        ) {
            onExportEpub?.let { onClick ->
                TachiTooltip(label = stringResource(R.string.entry_export_epub)) {
                    TachiIconButton(onClick = onClick) {
                        Icon(
                            painter = painterResource(UiR.drawable.ic_book_24dp),
                            contentDescription = stringResource(R.string.entry_export_epub),
                        )
                    }
                }
            }

            TachiTooltip(label = stringResource(R.string.entry_select_all)) {
                TachiIconButton(onClick = { onEvent(EntrySelectionEvent.AllSelected) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_select_all_24dp),
                        contentDescription = stringResource(R.string.entry_select_all),
                    )
                }
            }

            TachiTooltip(label = stringResource(R.string.entry_select_inverse)) {
                TachiIconButton(onClick = { onEvent(EntrySelectionEvent.Inverted) }) {
                    Icon(
                        painter = painterResource(R.drawable.ic_flip_to_back_24dp),
                        contentDescription = stringResource(R.string.entry_select_inverse),
                    )
                }
            }

            chapterMenu?.invoke()
        }
    }
}
