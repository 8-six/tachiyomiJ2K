package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.BatchMigrationEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent

const val BATCH_MIGRATION_OPTIONS_TAG = "batch_migration_options"

/** J2K's pre-migration step: what moves, which sources to search and how to pick a destination. */
@Composable
internal fun BatchMigrationOptionsPane(
    options: MigrationOptions,
    onEvent: (BatchMigrationEvent) -> Unit,
    contentPadding: PaddingValues,
) {
    val send = { event: MigrationOptionsEvent -> onEvent(BatchMigrationEvent.Options(event)) }

    Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).testTag(BATCH_MIGRATION_OPTIONS_TAG),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "flags") {
                MigrationFlagChips(
                    flags = options.values.flags,
                    onToggle = { flag -> send(MigrationOptionsEvent.FlagToggled(flag)) },
                )
            }

            item(key = "options_heading") { SectionTitle(stringResource(R.string.migration_options_heading)) }
            item(key = "first_source") {
                PickItem(
                    label = stringResource(R.string.migration_use_first_source),
                    selected = !options.values.isMostChapters,
                    onClick = { send(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = false)) },
                )
            }

            item(key = "most_chapters") {
                PickItem(
                    label = stringResource(R.string.migration_use_most_chapters),
                    selected = options.values.isMostChapters,
                    onClick = { send(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = true)) },
                )
            }

            item(key = "skip") {
                SkipItem(
                    checked = options.values.isPreMigrationSkipped,
                    onChange = { checked -> send(MigrationOptionsEvent.SkipPreMigrationToggled(checked)) },
                )
            }

            if (options.sources.isNotEmpty()) {
                item(key = "sources") {
                    MigrationSourceChips(
                        options = options,
                        onToggle = { id -> send(MigrationOptionsEvent.SourceToggled(id)) },
                    )
                }
            }
        }

        Button(
            onClick = { onEvent(BatchMigrationEvent.StartClicked) },
            modifier = Modifier.padding(16.dp).fillMaxWidth().heightIn(min = 48.dp),
        ) {
            Text(stringResource(R.string.migration_batch_start))
        }
    }
}

@Composable
private fun PickItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    TachiListItem(
        modifier = Modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        leadingContent = { RadioButton(selected = selected, onClick = null) },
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
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
    ) {
        Text(stringResource(R.string.migration_skip_next_time))
    }
}
