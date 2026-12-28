package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiBarField
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MIGRATION_QUERY_TAG = "migration_query"

/** J2K's "Search manually": the typed text replaces the title in the search over the picked sources. */
@Composable
internal fun MigrationSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current

    Surface(
        shape = CircleShape,
        color = tachiCardColor(),
        modifier = modifier.padding(horizontal = TachiTokens.CardMargin).fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(start = scaled(16.dp)), verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Filled.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            TachiBarField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = { Text(text = stringResource(R.string.migration_search_hint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions =
                    KeyboardActions(
                        onSearch = {
                            focus.clearFocus()
                            onSearch()
                        },
                    ),
                modifier = Modifier.weight(1f).testTag(MIGRATION_QUERY_TAG),
            )

            if (query.isNotEmpty()) {
                TachiIconButton(
                    icon = Icons.Filled.Close,
                    contentDescription = stringResource(UiR.string.ui_clear_search),
                    onClick = { onQueryChange("") },
                )
            }
        }
    }
}
