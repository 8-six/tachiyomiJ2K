package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceRow
import eu.kanade.tachiyomi.feature.migration.state.isSelected

const val MIGRATION_OPTIONS_TAG = "migration_options"

/** J2K's pre-migration step: which sources to search in which order, what moves and how to pick a destination. */
@Composable
internal fun MigrationOptionsPane(
    options: MigrationOptions,
    onEvent: (MigrationOptionsEvent) -> Unit,
    onStart: () -> Unit,
    contentPadding: PaddingValues,
) {
    Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).testTag(MIGRATION_OPTIONS_TAG),
            contentPadding = PaddingValues(vertical = LocalTachiSpacing.current.small),
        ) {
            item(key = "flags") {
                MigrationFlagChips(
                    flags = options.values.flags,
                    onToggle = { flag -> onEvent(MigrationOptionsEvent.FlagToggled(flag)) },
                    modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.scaled(16.dp)),
                )
            }

            item(key = "options_heading") { PaneTitle(stringResource(R.string.migration_options_heading)) }
            item(key = "first_source") {
                PickItem(
                    label = stringResource(R.string.migration_use_first_source),
                    selected = !options.values.isMostChapters,
                    onClick = { onEvent(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = false)) },
                )
            }

            item(key = "most_chapters") {
                PickItem(
                    label = stringResource(R.string.migration_use_most_chapters),
                    selected = options.values.isMostChapters,
                    onClick = { onEvent(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = true)) },
                )
            }

            item(key = "skip") {
                SkipItem(
                    checked = options.values.isPreMigrationSkipped,
                    onChange = { checked -> onEvent(MigrationOptionsEvent.SkipPreMigrationToggled(checked)) },
                )
            }

            item(key = "extra_search") {
                ExtraSearchField(
                    text = options.extraSearch,
                    onChange = { text -> onEvent(MigrationOptionsEvent.ExtraSearchChanged(text)) },
                )
            }

            sourceItems(options = options, onEvent = onEvent)
        }

        TachiFilledButton(
            onClick = onStart,
            enabled = options.isStartAvailable,
            modifier = Modifier.padding(LocalTachiSpacing.current.scaled(16.dp)).fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.migration_batch_start))
        }
    }
}

private fun LazyListScope.sourceItems(
    options: MigrationOptions,
    onEvent: (MigrationOptionsEvent) -> Unit,
) {
    item(key = "sources_heading") {
        PaneTitle(stringResource(R.string.migration_sources_heading))
        Text(
            text =
                stringResource(
                    if (options.sources.isEmpty()) R.string.migration_sources_none else R.string.migration_sources_hint,
                ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.scaled(16.dp)),
        )
    }

    items(items = options.orderedSources, key = { source -> source.id }) { source ->
        SourceItem(
            source = source,
            checked = options.isSelected(source.id),
            onToggle = { onEvent(MigrationOptionsEvent.SourceToggled(source.id)) },
            modifier = Modifier.animateItem(),
        )
    }
}

@Composable
private fun SourceItem(
    source: MigrationSourceRow,
    checked: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        modifier = modifier.toggleable(value = checked, onValueChange = { onToggle() }, role = Role.Checkbox),
        leadingContent = { TachiCheckbox(checked = checked) },
        trailingContent =
            source.language.takeIf { it.isNotBlank() }?.let { language ->
                { Text(language.uppercase()) }
            },
    ) {
        Text(source.name)
    }
}

@Composable
private fun PaneTitle(text: String) {
    TachiHeadingText(
        text = text,
        modifier =
            Modifier
                .padding(
                    start = LocalTachiSpacing.current.scaled(16.dp),
                    end = LocalTachiSpacing.current.scaled(16.dp),
                    top = LocalTachiSpacing.current.scaled(12.dp),
                    bottom = LocalTachiSpacing.current.scaled(4.dp),
                ),
    )
}

@Composable
private fun ExtraSearchField(
    text: String,
    onChange: (String) -> Unit,
) {
    val side = LocalTachiSpacing.current.scaled(16.dp)
    val gap = LocalTachiSpacing.current.scaled(4.dp)

    TachiTextField(
        value = text,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.migration_extra_search)) },
        placeholder = { Text(stringResource(R.string.migration_extra_search_example)) },
        singleLine = true,
        modifier = Modifier.padding(horizontal = side, vertical = gap).fillMaxWidth(),
    )
}

@Composable
private fun PickItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    TachiListItem(
        modifier = Modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        leadingContent = { TachiRadioButton(selected = selected) },
    ) {
        Text(label)
    }
}

@Composable
private fun SkipItem(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    TachiListItem(
        modifier = Modifier.toggleable(value = checked, onValueChange = onChange, role = Role.Switch),
        supportingContent = { Text(stringResource(R.string.migration_skip_next_time_supporting)) },
        trailingContent = { TachiSwitch(checked = checked) },
    ) {
        Text(stringResource(R.string.migration_skip_next_time))
    }
}
