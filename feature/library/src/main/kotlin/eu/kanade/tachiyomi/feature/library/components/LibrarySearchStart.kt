package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibrarySearchOption
import eu.kanade.tachiyomi.core.ui.R as UiR

const val LIBRARY_SEARCH_START_TAG = "library_search_start"

private const val SHORTCUT_COLUMNS = 3
private val ShortcutGap = 8.dp
private val ShortcutPadding = 12.dp

/** What the open, empty search shows in the place of the library: the last searches and what else can be looked for. */
@Suppress("UnstableCollections", "LongParameterList") // Both lists come from the screen state and change with it.
@Composable
internal fun LibrarySearchStart(
    history: List<String>,
    options: List<LibrarySearchOption>,
    onSearch: (String) -> Unit,
    onHistoryRemove: (String) -> Unit,
    onHistoryClear: () -> Unit,
    onOptionPick: (LibrarySearchOption) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .verticalScroll(rememberScrollState())
                .imePadding()
                .testTag(LIBRARY_SEARCH_START_TAG),
    ) {
        if (history.isNotEmpty()) {
            TachiSectionTitle(
                title = stringResource(R.string.library_search_recent),
                isOverCards = false,
                isFirst = true,
                action = {
                    TachiTextButton(onClick = onHistoryClear) {
                        Text(stringResource(R.string.library_search_history_clear))
                    }
                },
            )
            history.forEachIndexed { index, query ->
                HistoryRow(
                    query = query,
                    onSearch = { onSearch(query) },
                    onRemove = { onHistoryRemove(query) },
                    modifier = Modifier.tachiCardRow(isFirst = index == 0, isLast = index == history.lastIndex),
                )
            }
        }

        TachiSectionTitle(
            title = stringResource(R.string.library_search_by),
            isOverCards = false,
            isFirst = history.isEmpty(),
        )
        Column(
            verticalArrangement = Arrangement.spacedBy(scaled(ShortcutGap)),
            modifier =
                Modifier
                    .padding(horizontal = TachiTokens.CardMargin)
                    .padding(bottom = LocalTachiSpacing.current.medium),
        ) {
            Shortcuts.keys.filter { option -> option in options }.chunked(SHORTCUT_COLUMNS).forEach { row ->
                ShortcutRow(row = row, onOptionPick = onOptionPick)
            }
        }
    }
}

@Composable
private fun HistoryRow(
    query: String,
    onSearch: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier.clickable(role = Role.Button, onClick = onSearch),
        leadingContent = { Icon(painterResource(R.drawable.ic_history_24dp), contentDescription = null) },
        trailingContent = {
            TachiIconButton(
                icon = Icons.Default.Close,
                contentDescription = stringResource(UiR.string.ui_remove),
                onClick = onRemove,
            )
        },
        colors = tachiItemColors(),
    ) {
        Text(text = query, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Suppress("UnstableCollections") // Cut from the fixed list of shortcuts.
@Composable
private fun ShortcutRow(
    row: List<LibrarySearchOption>,
    onOptionPick: (LibrarySearchOption) -> Unit,
) {
    Row(horizontalArrangement = Arrangement.spacedBy(scaled(ShortcutGap))) {
        row.forEach { option ->
            Shortcut(option = option, onClick = { onOptionPick(option) }, modifier = Modifier.weight(1f))
        }

        repeat(SHORTCUT_COLUMNS - row.size) { Spacer(modifier = Modifier.weight(1f)) }
    }
}

@Composable
private fun Shortcut(
    option: LibrarySearchOption,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(scaled(ShortcutGap)),
        modifier =
            modifier
                .clip(MaterialTheme.shapes.large)
                .background(tachiCardColor())
                .clickable(role = Role.Button, onClick = onClick)
                .heightIn(min = TachiTokens.TouchTarget)
                .padding(horizontal = scaled(ShortcutPadding)),
    ) {
        Icon(
            painter = painterResource(Shortcuts.getValue(option)),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(ShortcutIcon),
        )
        Text(
            text = stringResource(ShortLabels[option] ?: option.label),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private val ShortcutIcon = 20.dp

// The words worth a button, each with its icon.
private val Shortcuts =
    mapOf(
        LibrarySearchOption.AUTHOR to R.drawable.ic_author_24dp,
        LibrarySearchOption.ARTIST to R.drawable.ic_brush_24dp,
        LibrarySearchOption.TAG to R.drawable.ic_label_outline_24dp,
        LibrarySearchOption.SOURCE to R.drawable.ic_browse_24dp,
        LibrarySearchOption.LANGUAGE to R.drawable.ic_translate_24dp,
        LibrarySearchOption.SERIES_TYPE to R.drawable.ic_library_books_24dp,
        LibrarySearchOption.DESCRIPTION to R.drawable.ic_sort_24dp,
        LibrarySearchOption.SCORE to R.drawable.ic_heart_outline_24dp,
        LibrarySearchOption.UNREAD to R.drawable.ic_eye_off_outline_24dp,
    )

// Names that fit a button, for the options whose own does not.
private val ShortLabels =
    mapOf(
        LibrarySearchOption.SERIES_TYPE to R.string.library_search_type,
        LibrarySearchOption.UNREAD to R.string.library_filter_unread,
    )

/** The search for [query] in the sources of Browse, after what the library has. */
@Composable
internal fun LibraryExploreRow(
    query: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier =
            modifier
                .padding(vertical = LocalTachiSpacing.current.small)
                .tachiCardRow(isFirst = true, isLast = true, margin = 0.dp)
                .clickable(role = Role.Button, onClick = onClick),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.ic_browse_24dp),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
            )
        },
        trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null) },
        colors = tachiItemColors(),
    ) {
        Text(
            text = stringResource(R.string.library_search_in_browse, query),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
