package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiCountRoll
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionTopBar
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySelection
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent

/**
 * How many chapters are picked, in the toolbar's place. A custom range says there which chapter to tap next. Back ends
 * the selection, as the close button does.
 */
@Composable
internal fun EntrySelectionTopBar(
    selection: EntrySelection,
    onEvent: (EntrySelectionEvent) -> Unit,
) {
    // The bar still shows while it fades out, when back must already leave the page.
    BackHandler(enabled = selection.isActive) { onEvent(EntrySelectionEvent.Cleared) }

    TachiSelectionTopBar(
        title = { SelectionTitle(selection = selection) },
        onClose = { onEvent(EntrySelectionEvent.Cleared) },
        onSelectAll = { onEvent(EntrySelectionEvent.AllSelected) },
        onInvert = { onEvent(EntrySelectionEvent.Inverted) },
    )
}

@Composable
private fun SelectionTitle(selection: EntrySelection) {
    val isReduced = LocalReduceMotion.current

    AnimatedContent(
        targetState = selection,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        transitionSpec = {
            tachiCountRoll(isUp = targetState.paths.size > initialState.paths.size, isReduced = isReduced)
        },
        contentKey = { it.paths.size },
        label = "selected count",
    ) { shown ->
        val count = shown.paths.size

        Text(
            text =
                when {
                    shown.rangeAction == null -> {
                        pluralStringResource(id = R.plurals.entry_selected_count, count = count, count)
                    }

                    count == 0 -> {
                        stringResource(R.string.entry_range_start)
                    }

                    else -> {
                        stringResource(R.string.entry_range_end)
                    }
                },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
