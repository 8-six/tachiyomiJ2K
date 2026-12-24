package eu.kanade.tachiyomi.feature.library.duplicates

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.feature.library.R

private val COVER_WIDTH = 40.dp
private val COVER_HEIGHT = 56.dp

/** Reads the library each time it shows, so a migration or a removal made meanwhile is reflected. */
@Composable
fun DuplicatesScreen(
    viewModel: DuplicatesViewModel,
    onEntryClick: (WorkKey) -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) { viewModel.refresh() }

    DuplicatesContent(
        state = state,
        onEntryClick = onEntryClick,
        onMigrate = onMigrate,
        onBack = onBack,
        modifier = modifier,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuplicatesContent(
    state: DuplicatesUiState,
    onEntryClick: (WorkKey) -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiScaffold(
        modifier = modifier,
        topBar = {
            TachiTopBar(
                title = stringResource(R.string.library_find_duplicates),
                navigationIcon = {
                    TachiTooltip(label = stringResource(R.string.library_back)) {
                        TachiIconButton(onClick = onBack, modifier = Modifier.size(TachiTokens.TouchTarget)) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = stringResource(R.string.library_back),
                            )
                        }
                    }
                },
            )
        },
    ) { padding ->
        when {
            state.isLoading -> {
                DelayedLoadingState(modifier = Modifier.fillMaxSize().padding(padding))
            }

            state.groups.isEmpty() -> {
                EmptyState(
                    title = stringResource(R.string.library_no_duplicates_found),
                    modifier = Modifier.fillMaxSize().padding(padding),
                )
            }

            else -> {
                DuplicateGroups(
                    state = state,
                    onEntryClick = onEntryClick,
                    onMigrate = onMigrate,
                    contentPadding = padding,
                )
            }
        }
    }
}

// J2K's layout: a header per group, its works, then Migrate, which keeps one and moves chapters and tracking.
@Composable
private fun DuplicateGroups(
    state: DuplicatesUiState,
    onEntryClick: (WorkKey) -> Unit,
    onMigrate: (List<WorkKey>) -> Unit,
    contentPadding: PaddingValues,
) {
    val spacing = LocalTachiSpacing.current

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = contentPadding) {
        state.groups.forEachIndexed { index, group ->
            val entries = group.entries

            if (index > 0) item(key = "divider-$index") { TachiDivider() }

            item(key = "header-${entries.first().key}") {
                Text(
                    text =
                        pluralStringResource(
                            id = R.plurals.library_duplicate_group,
                            count = entries.size,
                            entries.size,
                        ),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = spacing.medium, vertical = spacing.small),
                )
            }

            items(items = entries, key = { entry -> "entry-${entry.key}" }) { entry ->
                DuplicateRow(entry = entry, onClick = { onEntryClick(entry.key) })
            }

            item(key = "migrate-${entries.first().key}") {
                TachiTextButton(
                    onClick = { onMigrate(entries.map { entry -> entry.key }) },
                    modifier = Modifier.padding(horizontal = spacing.small),
                ) {
                    Text(text = stringResource(R.string.library_migrate))
                }
            }
        }
    }
}

@Composable
private fun DuplicateRow(
    entry: DuplicateEntry,
    onClick: () -> Unit,
) {
    TachiListItem(
        supportingContent = {
            Column {
                if (entry.sourceName.isNotEmpty()) {
                    Text(text = entry.sourceName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                if (entry.totalCount > 0) {
                    Text(
                        text =
                            pluralStringResource(
                                id = R.plurals.library_duplicate_read_progress,
                                count = entry.totalCount,
                                entry.readCount,
                                entry.totalCount,
                            ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        leadingContent = {
            CoverImage(
                model = sourceCover(sourceId = entry.key.sourceId, url = entry.coverUrl),
                contentDescription = null,
                // Taller than the row, so it brings its own room.
                modifier =
                    Modifier
                        .padding(vertical = LocalTachiSpacing.current.extraSmall)
                        .size(width = COVER_WIDTH, height = COVER_HEIGHT),
                shape = MaterialTheme.shapes.small,
            )
        },
        trailingContent =
            entry.unreadCount.takeIf { count -> count > 0 }?.let { count ->
                { Text(text = count.toString(), style = MaterialTheme.typography.labelLarge) }
            },
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
    ) {
        Text(text = entry.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
    }
}

@Preview
@Composable
private fun DuplicatesPreview() {
    TachiTheme(dynamicColor = false) {
        DuplicatesContent(
            state =
                DuplicatesUiState(
                    isLoading = false,
                    groups =
                        listOf(
                            DuplicateGroup(
                                listOf(
                                    previewEntry(path = "/a", sourceName = "MangaDex", unreadCount = 3),
                                    previewEntry(path = "/b", sourceName = "Comick", unreadCount = 0),
                                ),
                            ),
                        ),
                ),
            onEntryClick = {},
            onMigrate = {},
            onBack = {},
        )
    }
}

private fun previewEntry(
    path: String,
    sourceName: String,
    unreadCount: Int,
) = DuplicateEntry(
    key = WorkKey(sourceId = 1L, path = path),
    title = "Berserk",
    sourceName = sourceName,
    coverUrl = null,
    unreadCount = unreadCount,
)
