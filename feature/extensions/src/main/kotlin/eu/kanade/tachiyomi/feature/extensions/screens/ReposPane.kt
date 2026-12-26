package eu.kanade.tachiyomi.feature.extensions.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.LocalBottomBarPadding
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.bottomBarPadding
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.components.TabPageTop
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.feature.extensions.state.ReposUiState
import eu.kanade.tachiyomi.feature.extensions.state.ReposViewModel

/** The Repositories tab of Browse: the full screen's list under chips for the two kinds. */
@Composable
fun ReposPane(
    viewModel: ReposViewModel,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    ReposPaneContent(state = state, onEvent = viewModel::onEvent, modifier = modifier)
}

@Composable
fun ReposPaneContent(
    state: ReposUiState,
    onEvent: (ReposEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val snackbar = remember { SnackbarHostState() }

    state.message?.let { message -> ReposMessageEffect(message = message, host = snackbar, onEvent = onEvent) }

    Box(modifier = modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(scaled(8.dp)),
                modifier =
                    Modifier
                        .padding(horizontal = TachiTokens.ListHorizontalMargin)
                        .padding(top = LocalTachiSpacing.current.scaled(TabPageTop)),
            ) {
                RepoKind.entries.forEach { kind ->
                    TachiFilterChip(
                        label = stringResource(kind.tabTitle()),
                        selected = kind == state.kind,
                        onClick = { onEvent(ReposEvent.KindPicked(kind)) },
                    )
                }
            }

            if (state.isRefreshing) {
                TachiLinearProgress(modifier = Modifier.fillMaxWidth())
            }

            ReposBody(
                state = state,
                onEvent = onEvent,
                contentPadding = PaddingValues(bottom = LocalBottomBarPadding.current),
                modifier = Modifier.weight(1f),
            )
        }

        TachiSnackbarHost(hostState = snackbar, modifier = Modifier.align(Alignment.BottomCenter).bottomBarPadding())
    }

    ReposDialogs(state = state, onEvent = onEvent)
}

private fun RepoKind.tabTitle(): Int =
    if (this == RepoKind.PLUGIN) R.string.repos_tab_plugins else R.string.repos_tab_extensions
