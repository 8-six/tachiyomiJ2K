package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiMenuPages
import eu.kanade.tachiyomi.domain.library.LibraryGrouping
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val LIBRARY_MORE_TAG = "library_more_action"

/** What the library is grouped by, for the menu that changes it. */
@Immutable
internal data class LibraryGroupingChoice(
    val grouping: LibraryGrouping,
    val hasCategories: Boolean,
    val onPick: (LibraryGrouping) -> Unit,
)

/**
 * The menu beside the library's title. The filtered library has no [onUpdate] nor [onRandom]. [overflowItems] are the
 * app's own, and get the call that closes the menu.
 */
@Suppress("LongParameterList") // Each entry of the menu, and the app's own.
@Composable
internal fun LibraryOverflowMenu(
    grouping: LibraryGroupingChoice,
    onAppearance: () -> Unit,
    modifier: Modifier = Modifier,
    onUpdate: (() -> Unit)? = null,
    onRandom: (() -> Unit)? = null,
    overflowItems: (@Composable (onDismiss: () -> Unit) -> Unit)? = null,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val pick = { action: () -> Unit ->
        isExpanded = false
        action()
    }

    Box(modifier = modifier) {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(UiR.string.ui_more_options),
            onClick = { isExpanded = true },
            modifier = Modifier.testTag(LIBRARY_MORE_TAG),
        )

        TachiDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            var isOnGrouping by remember { mutableStateOf(false) }

            TachiMenuPages(page = isOnGrouping) { isGroupingShown ->
                if (isGroupingShown) {
                    LibraryGroupingPage(
                        choice = grouping,
                        onPick = { picked -> pick { grouping.onPick(picked) } },
                        onBack = { isOnGrouping = false },
                    )
                } else {
                    LibraryActions(
                        onUpdate = onUpdate?.let { update -> { pick(update) } },
                        onRandom = onRandom?.let { random -> { pick(random) } },
                        onGrouping = { isOnGrouping = true },
                        onAppearance = { pick(onAppearance) },
                    )

                    if (overflowItems != null) {
                        TachiMenuDivider()
                        overflowItems { isExpanded = false }
                    }
                }
            }
        }
    }
}

@Suppress("UnusedReceiverParameter") // The column of the menu holds the rows.
@Composable
private fun ColumnScope.LibraryActions(
    onUpdate: (() -> Unit)?,
    onRandom: (() -> Unit)?,
    onGrouping: () -> Unit,
    onAppearance: () -> Unit,
) {
    onUpdate?.let { update ->
        LibraryMenuItem(
            label = stringResource(R.string.library_update),
            icon = R.drawable.ic_sync_24dp,
            onClick = update,
        )
    }

    onRandom?.let { random ->
        LibraryMenuItem(
            label = stringResource(R.string.library_random),
            icon = R.drawable.ic_shuffle_24dp,
            onClick = random,
        )
    }

    LibraryMenuPageItem(
        label = stringResource(R.string.library_group_by),
        icon = R.drawable.ic_label_outline_24dp,
        onClick = onGrouping,
    )
    LibraryMenuItem(
        label = stringResource(R.string.library_appearance),
        icon = R.drawable.ic_tune_24dp,
        onClick = onAppearance,
    )
}

@Composable
private fun ColumnScope.LibraryGroupingPage(
    choice: LibraryGroupingChoice,
    onPick: (LibraryGrouping) -> Unit,
    onBack: () -> Unit,
) {
    val options = remember(choice.hasCategories) { libraryGroupingOptions(choice.hasCategories) }

    LibraryMenuChoice(
        title = stringResource(R.string.library_group_by),
        options = options.map { option -> stringResource(option.labelRes(choice.hasCategories)) },
        selected = options.indexOf(choice.grouping.shownWith(choice.hasCategories)),
        onSelect = { index -> onPick(options[index]) },
        onBack = onBack,
        icons = options.map { option -> option.iconRes() },
    )
}
