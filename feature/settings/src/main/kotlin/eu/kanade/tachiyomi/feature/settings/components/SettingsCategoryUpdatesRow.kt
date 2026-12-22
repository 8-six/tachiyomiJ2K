package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem

/**
 * J2K's tri-state list: a tap cycles a category through not set, included and excluded. No included category means
 * every category is updated.
 */
@Composable
internal fun SettingsCategoryUpdatesRow(
    item: SettingsItem,
    updates: SettingsCategoryUpdates,
    onConfirm: (included: Set<String>, excluded: Set<String>) -> Unit,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
) {
    var isDialogOpen by rememberSaveable { mutableStateOf(false) }
    val isModified = item.key in marks.modifiedKeys
    val all = stringResource(R.string.all)
    val includedNames = updates.names(updates.included).ifEmpty { listOf(all) }.joinToString()
    val excludedNames = updates.names(updates.excluded)

    SettingsHighlight(isHighlighted = item.key == marks.highlightKey, modifier = modifier) {
        ListItem(
            colors = tachiItemColors(),
            supportingContent = {
                Column {
                    Text(
                        text = stringResource(R.string.include_, includedNames),
                        color = MaterialTheme.colorScheme.primary,
                    )

                    if (excludedNames.isNotEmpty()) {
                        Text(text = stringResource(R.string.exclude_, excludedNames.joinToString()))
                    }
                }
            },
            trailingContent =
                if (isModified) {
                    { RestoreButton(item = item, defaultLabel = all, marks = marks) }
                } else {
                    null
                },
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = TachiTokens.TouchTarget)
                    .clickable(role = Role.Button, onClick = { isDialogOpen = true }),
        ) {
            SettingsTitle(item = item, isModified = isModified)
        }
    }

    if (isDialogOpen) {
        CategoryUpdatesDialog(
            item = item,
            updates = updates,
            onConfirm = { included, excluded ->
                isDialogOpen = false
                onConfirm(included, excluded)
            },
            onDismiss = { isDialogOpen = false },
        )
    }
}

@Composable
private fun CategoryUpdatesDialog(
    item: SettingsItem,
    updates: SettingsCategoryUpdates,
    onConfirm: (included: Set<String>, excluded: Set<String>) -> Unit,
    onDismiss: () -> Unit,
) {
    var included by remember(updates) { mutableStateOf(updates.included) }
    var excluded by remember(updates) { mutableStateOf(updates.excluded) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = stringResource(item.titleRes)) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                updates.categories.forEach { (id, name) ->
                    CategoryOption(
                        name = name,
                        isIncluded = id in included,
                        isExcluded = id in excluded,
                        onClick = {
                            // Not set, then included, then excluded, then not set again, as J2K cycles.
                            when (id) {
                                in included -> {
                                    included = included - id
                                    excluded = excluded + id
                                }

                                in excluded -> {
                                    excluded = excluded - id
                                }

                                else -> {
                                    included = included + id
                                }
                            }
                        },
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(included, excluded) }) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun CategoryOption(
    name: String,
    isIncluded: Boolean,
    isExcluded: Boolean,
    onClick: () -> Unit,
) {
    val state =
        stringResource(
            when {
                isIncluded -> R.string.category_included
                isExcluded -> R.string.category_excluded
                else -> R.string.category_neutral
            },
        )

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = TachiTokens.TouchTarget)
                .clickable(role = Role.Checkbox, onClick = onClick)
                .semantics { stateDescription = state },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(TachiTokens.TouchTarget)) {
            if (isExcluded) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            } else {
                Checkbox(checked = isIncluded, onCheckedChange = null)
            }
        }

        Spacer(modifier = Modifier.width(LocalTachiSpacing.current.small))
        Text(text = name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
