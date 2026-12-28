package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiCountRoll
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntrySelection
import eu.kanade.tachiyomi.feature.manga.state.EntrySelectionEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/**
 * J2K's action mode in the toolbar's place: close, how many chapters are picked, select all and invert. A custom range
 * says there which chapter to tap next. Back ends the selection, as the close button does.
 */
@Composable
internal fun EntrySelectionTopBar(
    selection: EntrySelection,
    onEvent: (EntrySelectionEvent) -> Unit,
) {
    // The bar still shows while it fades out, when back must already leave the page.
    BackHandler(enabled = selection.isActive) { onEvent(EntrySelectionEvent.Cleared) }

    TachiTopBar(
        title = { SelectionTitle(selection = selection) },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.Filled.Close,
                contentDescription = stringResource(R.string.entry_selection_close),
                onClick = { onEvent(EntrySelectionEvent.Cleared) },
            )
        },
        actions = {
            BarButton(
                label = UiR.string.ui_select_all,
                icon = R.drawable.ic_select_all_24dp,
                onClick = { onEvent(EntrySelectionEvent.AllSelected) },
            )
            BarButton(
                label = R.string.entry_select_inverse,
                icon = R.drawable.ic_flip_to_back_24dp,
                onClick = { onEvent(EntrySelectionEvent.Inverted) },
            )
        },
        expandedHeight = EntryBarHeight,
        isTransparent = true,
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

@Composable
private fun BarButton(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    TachiTooltip(label = stringResource(label)) {
        TachiIconButton(onClick = onClick) {
            Icon(painter = painterResource(icon), contentDescription = stringResource(label))
        }
    }
}
