package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.data.stats.StatsSort
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem
import eu.kanade.tachiyomi.feature.more.R

/** J2K's sort control: the chosen sort and its icon at the right above the chart. */
@Composable
internal fun StatsSortRow(
    sort: StatsSort,
    onSortSelect: (StatsSort) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isOpen by rememberSaveable { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxWidth().padding(horizontal = scaled(12.dp)),
        contentAlignment = Alignment.CenterEnd,
    ) {
        Row(
            modifier =
                Modifier
                    .defaultMinSize(minHeight = TachiTokens.TouchTarget)
                    .clickable { isOpen = true }
                    .padding(horizontal = scaled(4.dp)),
            horizontalArrangement = Arrangement.spacedBy(scaled(6.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(sortName(sort)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = ALPHA_SORT),
            )
            Icon(
                painter = painterResource(R.drawable.ic_stats_sort_24dp),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurface.copy(alpha = ALPHA_SORT),
            )
        }

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            StatsSort.entries.forEach { choice ->
                TachiMenuItem(
                    text = { Text(text = stringResource(sortName(choice))) },
                    onClick = {
                        isOpen = false
                        onSortSelect(choice)
                    },
                    modifier = Modifier.semantics { selected = choice == sort },
                    leadingIcon = {
                        if (choice == sort) {
                            Icon(imageVector = Icons.Filled.Check, contentDescription = null)
                        }
                    },
                )
            }
        }
    }
}

private const val ALPHA_SORT = 0.8f
