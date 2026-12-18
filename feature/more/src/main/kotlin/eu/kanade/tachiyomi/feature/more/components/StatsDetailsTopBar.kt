package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.more.R

/** J2K's top bar with a search icon that expands into the field searching the rows. */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("LongParameterList") // The search state and its callbacks are the top bar's whole contract.
@Composable
internal fun StatsDetailsTopBar(
    title: String,
    isSearching: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchOpen: () -> Unit,
    onSearchClose: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusRequester = remember { FocusRequester() }

    SideEffect {
        if (isSearching) focusRequester.requestFocus()
    }

    TopAppBar(
        title = {
            if (isSearching) {
                OutlinedTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    placeholder = { Text(text = stringResource(R.string.stats_search_rows), maxLines = 1) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                )
            } else {
                Text(text = title)
            }
        },
        navigationIcon = {
            if (isSearching) {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.stats_search_close),
                    onClick = onSearchClose,
                )
            } else {
                TachiIconButton(
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.more_back),
                    onClick = onBack,
                )
            }
        },
        actions = {
            if (isSearching) {
                if (query.isNotEmpty()) {
                    TachiIconButton(
                        icon = Icons.Filled.Clear,
                        contentDescription = stringResource(R.string.stats_search_clear),
                        onClick = { onQueryChange("") },
                    )
                }
            } else {
                TachiIconButton(
                    icon = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.stats_search),
                    onClick = onSearchOpen,
                )
            }
        },
        modifier = modifier,
    )
}
