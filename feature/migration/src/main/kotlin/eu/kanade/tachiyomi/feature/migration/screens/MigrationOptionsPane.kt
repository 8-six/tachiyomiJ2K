package eu.kanade.tachiyomi.feature.migration.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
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
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.tachiCardRow
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.core.ui.components.tachiRowMotion
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.components.MigrationFlagChips
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptions
import eu.kanade.tachiyomi.feature.migration.state.MigrationOptionsEvent
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceRow
import eu.kanade.tachiyomi.feature.migration.state.isSelected
import eu.kanade.tachiyomi.core.ui.R as UiR

const val MIGRATION_OPTIONS_TAG = "migration_options"

// The 56 dp button with its 16 dp of space above and below.
private val ButtonRoom = 88.dp

/** J2K's pre-migration step: which sources to search in which order, what moves and how to pick a destination. */
@Composable
internal fun MigrationOptionsPane(
    options: MigrationOptions,
    onEvent: (MigrationOptionsEvent) -> Unit,
    contentPadding: PaddingValues,
    /** Set for one work, which asks what moves on its own page and has no step to skip. The batch's button floats. */
    onSearch: (() -> Unit)? = null,
) {
    val isForBatch = onSearch == null
    val small = LocalTachiSpacing.current.small

    Column(modifier = Modifier.padding(contentPadding).fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.weight(1f).testTag(MIGRATION_OPTIONS_TAG),
            contentPadding = PaddingValues(top = small, bottom = if (isForBatch) small + ButtonRoom else small),
        ) {
            if (isForBatch) flagItems(options = options, onEvent = onEvent)

            criteriaItems(options = options, onEvent = onEvent, isForBatch = isForBatch)
            sourceItems(options = options, onEvent = onEvent)
        }

        if (onSearch != null) {
            TachiFilledButton(
                onClick = onSearch,
                enabled = options.isStartAvailable,
                modifier =
                    Modifier
                        .padding(LocalTachiSpacing.current.scaled(16.dp))
                        .fillMaxWidth()
                        .heightIn(min = TachiTokens.TouchTarget),
            ) {
                Text(stringResource(UiR.string.ui_search))
            }
        }
    }
}

private fun LazyListScope.flagItems(
    options: MigrationOptions,
    onEvent: (MigrationOptionsEvent) -> Unit,
) {
    item(key = "flags_heading") {
        TachiSectionTitle(
            title = stringResource(R.string.migration_flags_heading),
            isFirst = true,
        )
    }

    item(key = "flags") {
        Box(
            modifier =
                Modifier
                    .tachiCardRow(isFirst = true, isLast = true)
                    .fillMaxWidth()
                    .padding(LocalTachiSpacing.current.scaled(16.dp)),
        ) {
            MigrationFlagChips(
                flags = options.values.flags,
                onToggle = { flag -> onEvent(MigrationOptionsEvent.FlagToggled(flag)) },
            )
        }
    }
}

private fun LazyListScope.criteriaItems(
    options: MigrationOptions,
    onEvent: (MigrationOptionsEvent) -> Unit,
    isForBatch: Boolean,
) {
    item(key = "options_heading") {
        TachiSectionTitle(title = stringResource(R.string.migration_options_heading), isFirst = !isForBatch)
    }

    item(key = "first_source") {
        PickItem(
            label = stringResource(R.string.migration_use_first_source),
            selected = !options.values.isMostChapters,
            onClick = { onEvent(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = false)) },
            modifier = Modifier.tachiCardRow(isFirst = true, isLast = false),
        )
    }

    item(key = "most_chapters") {
        PickItem(
            label = stringResource(R.string.migration_use_most_chapters),
            selected = options.values.isMostChapters,
            onClick = { onEvent(MigrationOptionsEvent.MostChaptersSelected(isMostChapters = true)) },
            modifier = Modifier.tachiCardRow(isFirst = false, isLast = false),
        )
    }

    if (isForBatch) {
        item(key = "skip") {
            SkipItem(
                checked = options.values.isPreMigrationSkipped,
                onChange = { checked -> onEvent(MigrationOptionsEvent.SkipPreMigrationToggled(checked)) },
                modifier = Modifier.tachiCardRow(isFirst = false, isLast = false),
            )
        }
    }

    item(key = "extra_search") {
        Box(
            modifier =
                Modifier
                    .tachiCardRow(isFirst = false, isLast = true)
                    .padding(
                        horizontal = LocalTachiSpacing.current.scaled(16.dp),
                        vertical = LocalTachiSpacing.current.scaled(8.dp),
                    ),
        ) {
            ExtraSearchField(
                text = options.extraSearch,
                onChange = { text -> onEvent(MigrationOptionsEvent.ExtraSearchChanged(text)) },
            )
        }
    }
}

private fun LazyListScope.sourceItems(
    options: MigrationOptions,
    onEvent: (MigrationOptionsEvent) -> Unit,
) {
    item(key = "sources_heading") {
        Column {
            TachiSectionTitle(title = stringResource(R.string.migration_sources_heading))
            val hint =
                stringResource(
                    if (options.sources.isEmpty()) {
                        R.string.migration_sources_none
                    } else {
                        R.string.migration_sources_hint
                    },
                )

            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.padding(
                        start = TachiTokens.CardTextMargin,
                        end = TachiTokens.CardTextMargin,
                        bottom = LocalTachiSpacing.current.scaled(8.dp),
                    ),
            )
        }
    }

    itemsIndexed(items = options.orderedSources, key = { _, source -> source.id }) { index, source ->
        SourceItem(
            source = source,
            checked = options.isSelected(source.id),
            onToggle = { onEvent(MigrationOptionsEvent.SourceToggled(source.id)) },
            modifier =
                tachiRowMotion()
                    .tachiCardRow(
                        isFirst = index == 0,
                        isLast = index == options.orderedSources.lastIndex,
                    ),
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
        colors = tachiItemColors(),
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
private fun ExtraSearchField(
    text: String,
    onChange: (String) -> Unit,
) {
    TachiTextField(
        value = text,
        onValueChange = onChange,
        label = { Text(stringResource(R.string.migration_extra_search)) },
        placeholder = { Text(stringResource(R.string.migration_extra_search_example)) },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun PickItem(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiListItem(
        colors = tachiItemColors(),
        modifier = modifier.selectable(selected = selected, onClick = onClick, role = Role.RadioButton),
        leadingContent = { TachiRadioButton(selected = selected) },
    ) {
        Text(label)
    }
}

@Composable
private fun SkipItem(
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiSettingRow(
        modifier = modifier.toggleable(value = checked, onValueChange = onChange, role = Role.Switch),
        supportingContent = { Text(stringResource(R.string.migration_skip_next_time_supporting)) },
        trailingContent = { TachiSwitch(checked = checked) },
        isOnCard = true,
    ) {
        Text(stringResource(R.string.migration_skip_next_time))
    }
}
