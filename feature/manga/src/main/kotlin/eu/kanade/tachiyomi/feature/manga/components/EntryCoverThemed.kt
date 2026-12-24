package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.feature.manga.state.EntryViewModel
import eu.kanade.tachiyomi.feature.manga.state.themeAccent

/** The details screen's cover colors for a sheet that another module draws over it. */
@Composable
fun EntryCoverThemed(
    viewModel: EntryViewModel,
    content: @Composable () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    EntryCoverTheme(accent = state.themeAccent, content = content)
}
