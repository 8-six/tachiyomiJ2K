package eu.kanade.tachiyomi.feature.browse.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.browse.components.SourceCategoryDialogs
import eu.kanade.tachiyomi.feature.browse.state.SourceCategorySettingsViewModel

/** The source category dialogs a settings row opens, over whatever page the app shows. */
@Composable
fun SourceCategorySettingsDialogs(viewModel: SourceCategorySettingsViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    SourceCategoryDialogs(state = state, onEvent = viewModel::onEvent)
}
