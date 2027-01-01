package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.tachiBarSwap
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's 56 dp toolbar; the list reserves the same height under the status bar. */
internal val EntryBarHeight = 56.dp

/**
 * J2K's details toolbar: back, download and the overflow menu, or the selection's own bar while chapters are picked. It
 * is clear over the header's backdrop and takes a surface color as the header scrolls under it, with the work's title
 * once the header's own has passed. The selection has that color from the start.
 */
@Suppress("LongParameterList") // The bar callbacks are separate inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryTopBar(
    state: EntryUiState,
    /** The bar's opacity for where the list is scrolled to; read only while drawing. */
    opacity: () -> Float,
    isTitleShown: Boolean,
    actions: EntryActions,
    onScanlators: () -> Unit,
) {
    var pending by remember { mutableStateOf<EntryMassAction?>(null) }
    // J2K asks before removing downloads or marking every chapter; downloads start at once.
    val request = { action: EntryMassAction ->
        if (action.isConfirmed) pending = action else actions.onMassAction(action)
    }

    val surface = MaterialTheme.colorScheme.surfaceContainer
    val isReduced = LocalReduceMotion.current
    val selectionOpacity by animateFloatAsState(
        targetValue = if (state.selection.isActive) 1f else 0f,
        animationSpec = if (isReduced) snap() else MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "selection",
    )

    pending?.let { action ->
        PendingMassAction(action = action, onConfirm = actions.onMassAction, onClose = { pending = null })
    }

    AnimatedContent(
        targetState = state.selection,
        // Drawn here, not by the bar, so scrolling repaints it and recomposes nothing.
        modifier =
            Modifier.drawBehind {
                drawRect(color = surface, alpha = maxOf(a = opacity(), b = selectionOpacity))
            },
        transitionSpec = { tachiBarSwap(isReduced) },
        contentKey = { it.isActive },
        label = "toolbar",
    ) { selection ->
        if (selection.isActive) {
            EntrySelectionTopBar(selection = selection, onEvent = actions.onSelectionEvent)
        } else {
            DetailsBar(
                state = state,
                opacity = opacity,
                isTitleShown = isTitleShown,
                actions = actions,
                onScanlators = onScanlators,
                onMassAction = request,
            )
        }
    }
}

@Suppress("LongParameterList") // The bar callbacks are separate inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DetailsBar(
    state: EntryUiState,
    opacity: () -> Float,
    isTitleShown: Boolean,
    actions: EntryActions,
    onScanlators: () -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
) {
    TachiTopBar(
        title = { if (isTitleShown) BarTitle(title = state.title, opacity = opacity) },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
                onClick = actions.onBack,
            )
        },
        actions = {
            BarActions(state = state, actions = actions, onScanlators = onScanlators, onMassAction = onMassAction)
        },
        expandedHeight = EntryBarHeight,
        isTransparent = true,
    )
}

@Composable
private fun RowScope.BarActions(
    state: EntryUiState,
    actions: EntryActions,
    onScanlators: () -> Unit,
    onMassAction: (EntryMassAction) -> Unit,
) {
    val isLoaded = !state.isLoading && !state.isMissing

    // It keeps its place from the first frame, off until there are chapters to act on.
    if (!state.isMissing && !state.header.isLocal) {
        EntryDownloadMenuButton(
            isEnabled = isLoaded && state.chapters.isNotEmpty(),
            choices = state.massChoices,
            onAction = onMassAction,
            onSelectionEvent = actions.onSelectionEvent,
        )
    }

    EntryOverflowMenu(
        state = state.takeIf { isLoaded },
        actions = actions,
        onScanlators = onScanlators,
        onMassAction = onMassAction,
    )
}

@Composable
private fun BarTitle(
    title: String,
    opacity: () -> Float,
) {
    Text(
        text = title,
        modifier = Modifier.graphicsLayer { alpha = opacity() },
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * How opaque the bar is: it follows the first [distance] pixels of scroll, the room over the header's content, so it
 * is solid before any of it passes under, and is solid at once when the list is past the header.
 */
internal fun barOpacity(
    index: Int,
    offset: Int,
    distance: Int,
): Float =
    if (index > 0 || distance <= 0) 1f else (offset.toFloat() / distance).coerceIn(minimumValue = 0f, maximumValue = 1f)

@Composable
private fun PendingMassAction(
    action: EntryMassAction,
    onConfirm: (EntryMassAction) -> Unit,
    onClose: () -> Unit,
) {
    EntryMassConfirmDialog(
        action = action,
        onConfirm = {
            onClose()
            onConfirm(action)
        },
        onDismiss = onClose,
    )
}
