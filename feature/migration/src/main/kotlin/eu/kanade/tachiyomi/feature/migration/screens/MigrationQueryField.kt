package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.migration.R

const val MIGRATION_QUERY_TAG = "migration_query"

/** J2K's "Search manually": the typed text replaces the title in the search over the picked sources. */
@Composable
internal fun MigrationQueryField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTextField(
        value = query,
        onValueChange = onQueryChange,
        label = { Text(stringResource(R.string.migration_search_label)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        trailingIcon = {
            TachiTooltip(label = stringResource(R.string.migration_search_action)) {
                TachiIconButton(onClick = onSearch) {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = stringResource(R.string.migration_search_action),
                    )
                }
            }
        },
        modifier = modifier.fillMaxWidth().testTag(MIGRATION_QUERY_TAG),
    )
}
