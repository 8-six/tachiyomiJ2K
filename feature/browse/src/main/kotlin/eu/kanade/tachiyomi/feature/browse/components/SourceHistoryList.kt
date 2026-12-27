package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge
import eu.kanade.tachiyomi.feature.browse.R
import eu.kanade.tachiyomi.feature.browse.state.SearchHistoryEntry
import eu.kanade.tachiyomi.feature.browse.state.SourceSearchLists

const val SOURCE_HISTORY_TAG = "source_history"
const val SOURCE_HISTORY_CLEAR_TAG = "source_history_clear"

/** The tag of a remembered search. */
fun sourceHistoryTag(entry: SearchHistoryEntry): String = "source_history_${entry.name ?: "recent"}_${entry.id}"

private val RowPadding = 16.dp
private val RowGap = 16.dp

/** J2K's search history under an empty search: saved searches first, then recent ones, newest first. */
@Composable
internal fun SourceHistoryList(
    history: SourceSearchLists,
    actions: SourceHistoryActions,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    LazyColumn(modifier = modifier.fillMaxSize().testTag(SOURCE_HISTORY_TAG), contentPadding = contentPadding) {
        if (history.saved.isNotEmpty()) {
            item(key = "saved_title") {
                TachiSectionTitle(
                    title = stringResource(R.string.source_history_saved),
                    isFirst = true,
                )
            }

            entries(entries = history.saved, icon = R.drawable.ic_bookmark_outline_24dp, actions = actions)
        }

        if (history.recent.isNotEmpty()) {
            item(key = "recent_title") {
                TachiSectionTitle(
                    title = stringResource(R.string.source_history_recent),
                    action = {
                        TachiIconButton(
                            icon = Icons.Default.Delete,
                            contentDescription = stringResource(R.string.source_history_clear),
                            onClick = actions.onClear,
                            modifier = Modifier.testTag(SOURCE_HISTORY_CLEAR_TAG),
                        )
                    },
                )
            }

            entries(entries = history.recent, icon = R.drawable.ic_history_24dp, actions = actions)
        }
    }
}

private fun LazyListScope.entries(
    entries: List<SearchHistoryEntry>,
    icon: Int,
    actions: SourceHistoryActions,
) {
    itemsIndexed(items = entries, key = { _, entry -> sourceHistoryTag(entry) }) { index, entry ->
        HistoryRow(
            entry = entry,
            icon = icon,
            actions = actions,
            modifier =
                Modifier
                    .tachiCardRow(isFirst = index == 0, isLast = index == entries.lastIndex)
                    .testTag(sourceHistoryTag(entry)),
        )
    }
}

@Composable
private fun HistoryRow(
    entry: SearchHistoryEntry,
    icon: Int,
    actions: SourceHistoryActions,
    modifier: Modifier = Modifier,
) {
    val title = entry.name ?: entry.query.ifBlank { stringResource(R.string.source_history_filters_only) }
    val details =
        listOfNotNull(entry.query.takeIf { entry.name != null && it.isNotBlank() })
            .plus(entry.filters.map { filter -> filter.name })
            .joinToString()

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable { actions.onClick(entry) }
                .padding(start = scaled(RowPadding), end = LocalTachiSpacing.current.trailingIconEdge),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(scaled(RowGap)),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(TachiTokens.Icon),
        )

        Column(modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.extraSmall)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (details.isNotBlank()) {
                Text(
                    text = details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        TachiIconButton(
            icon = Icons.Default.Close,
            contentDescription = stringResource(R.string.source_history_remove, title),
            onClick = { actions.onRemove(entry) },
        )
    }
}
