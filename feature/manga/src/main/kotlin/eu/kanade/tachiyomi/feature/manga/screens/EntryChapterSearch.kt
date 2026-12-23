package eu.kanade.tachiyomi.feature.manga.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow

/** J2K's chapter search matches the chapter name and the scanlator, ignoring case. */
internal fun List<EntryChapterRow>.matching(query: String?): List<EntryChapterRow> {
    val text = query?.trim().orEmpty()

    if (text.isEmpty()) return this

    return filter { row ->
        row.title.contains(text, ignoreCase = true) || row.scanlator.orEmpty().contains(text, ignoreCase = true)
    }
}

// The details toolbar turns into a search field, as J2K's search action does.
@Suppress("UnnecessaryLaunchedEffect")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun EntryChapterSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onClose: () -> Unit,
) {
    val focus = remember { FocusRequester() }

    BackHandler(onBack = onClose)
    // The field must be attached before it can take focus, so the request waits for the first frame.
    LaunchedEffect(focus) { focus.requestFocus() }

    TopAppBar(
        expandedHeight = EntryBarHeight,
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.entry_close),
                onClick = onClose,
            )
        },
        title = {
            TextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.entry_search_chapters)) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                colors =
                    TextFieldDefaults.colors(
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent,
                        focusedIndicatorColor = Color.Transparent,
                        unfocusedIndicatorColor = Color.Transparent,
                    ),
                modifier = Modifier.focusRequester(focus),
            )
        },
        actions = {
            if (query.isNotEmpty()) {
                TachiIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(R.string.entry_search_clear),
                    onClick = { onQueryChange("") },
                )
            }
        },
    )
}
