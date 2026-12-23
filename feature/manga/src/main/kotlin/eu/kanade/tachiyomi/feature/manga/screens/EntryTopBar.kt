package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryMassAction
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

/** J2K's 56 dp toolbar; the list reserves the same height under the status bar. */
internal val EntryBarHeight = 56.dp

/**
 * J2K's details toolbar: back, chapter search, download and the overflow menu. It is clear over the header's backdrop
 * and takes a surface color, with the work's title, once the header scrolls away.
 */
@Suppress("LongParameterList") // The bar callbacks are separate inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryTopBar(
    state: EntryUiState,
    isScrolled: Boolean,
    isTitleShown: Boolean,
    actions: EntryActions,
    onScanlators: () -> Unit,
    onSearch: () -> Unit = {},
) {
    val isLoaded = !state.isLoading && !state.isMissing
    // Search and download keep their place from the first frame, off until there are chapters to act on.
    val hasChapters = isLoaded && state.chapters.isNotEmpty()
    var pending by remember { mutableStateOf<EntryMassAction?>(null) }
    // J2K asks before removing downloads or marking every chapter; downloads start at once.
    val request = { action: EntryMassAction ->
        if (action.isConfirmed) pending = action else actions.onMassAction(action)
    }

    val container by barColor(isScrolled)

    pending?.let { action ->
        PendingMassAction(action = action, onConfirm = actions.onMassAction, onClose = { pending = null })
    }

    TopAppBar(
        title = {
            AnimatedVisibility(visible = isTitleShown, enter = fadeIn(), exit = fadeOut()) {
                Text(state.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.entry_back),
                onClick = actions.onBack,
            )
        },
        actions = {
            if (!state.isMissing) {
                TachiIconButton(
                    icon = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.entry_search_chapters),
                    onClick = onSearch,
                    enabled = hasChapters,
                )
            }

            if (!state.isMissing && !state.header.isLocal) {
                EntryDownloadMenuButton(
                    isEnabled = hasChapters,
                    onAction = request,
                    onSelectionEvent = actions.onSelectionEvent,
                )
            }

            EntryOverflowMenu(
                state = state.takeIf { isLoaded },
                actions = actions,
                onScanlators = onScanlators,
                onMassAction = request,
            )
        },
        expandedHeight = EntryBarHeight,
        colors =
            TopAppBarDefaults.topAppBarColors(
                containerColor = container,
                scrolledContainerColor = container,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurface,
            ),
    )
}

@Composable
private fun barColor(isScrolled: Boolean): State<Color> {
    val surface = MaterialTheme.colorScheme.surfaceContainer

    return animateColorAsState(
        targetValue = if (isScrolled) surface else surface.copy(alpha = 0f),
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "bar",
    )
}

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
