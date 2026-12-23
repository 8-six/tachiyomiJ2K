package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipAnchorPosition
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TooltipState
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryDisplaySettings
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private const val SHOWN_MILLIS = 5_000L

/** J2K's tip over a category's title, shown only by [show], never by a press. */
@OptIn(ExperimentalMaterial3Api::class)
@Stable
internal class EditCategoryTip(
    val tooltip: TooltipState,
    private val scope: CoroutineScope,
) {
    /** Five seconds on screen, as in J2K. */
    fun show() {
        scope.launch {
            withTimeoutOrNull(SHOWN_MILLIS) { tooltip.show() }
            tooltip.dismiss()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun rememberEditCategoryTip(): EditCategoryTip {
    val tooltip = rememberTooltipState(isPersistent = true)
    val scope = rememberCoroutineScope()

    return remember(tooltip, scope) { EditCategoryTip(tooltip = tooltip, scope = scope) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryEditCategoryTip(
    tip: EditCategoryTip?,
    modifier: Modifier = Modifier,
    title: @Composable () -> Unit,
) {
    if (tip == null) {
        Box(modifier = modifier) { title() }
    } else {
        // TooltipBox does not hand its modifier to the outer layout, so the box takes the row's weight.
        Box(modifier = modifier) {
            TooltipBox(
                positionProvider = TooltipDefaults.rememberTooltipPositionProvider(TooltipAnchorPosition.Above),
                tooltip = { PlainTooltip { Text(stringResource(R.string.library_long_press_category_tip)) } },
                state = tip.tooltip,
                focusable = false,
                enableUserInput = false,
                content = title,
            )
        }
    }
}

/** A header's fold: it also shows J2K's tip about the long press, the first time a category is folded. */
internal fun foldAction(
    toggle: LibraryEvent.CollapseEvent,
    display: LibraryDisplaySettings,
    tip: EditCategoryTip,
    onEvent: (LibraryEvent) -> Unit,
): () -> Unit =
    {
        onEvent(toggle)

        if (display.isLongPressTipPending && toggle is LibraryEvent.CategoryCollapsedToggled) {
            onEvent(LibraryEvent.DisplaySettingsChanged(display.copy(isLongPressTipPending = false)))
            tip.show()
        }
    }
