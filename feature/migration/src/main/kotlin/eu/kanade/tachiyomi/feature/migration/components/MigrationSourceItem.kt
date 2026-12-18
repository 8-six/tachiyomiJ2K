package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceGroup

/**
 * J2K's `SourceHolder`: the source icon, "Name (count)", the language or a red "not installed", and an "All"
 * button.
 */
@Composable
internal fun MigrationSourceItem(
    group: MigrationSourceGroup,
    iconUrl: String?,
    onClick: () -> Unit,
    onAllClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val allDescription = stringResource(R.string.migration_source_all_description, group.displayName)

    ListItem(
        leadingContent = { MigrationSourceIcon(name = group.displayName, url = iconUrl) },
        supportingContent =
            when {
                !group.isInstalled -> {
                    {
                        Text(
                            text = stringResource(R.string.migration_source_not_installed),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }

                group.language.isNotEmpty() -> {
                    { Text(languageName(group.language, locale)) }
                }

                else -> {
                    null
                }
            },
        trailingContent = {
            TextButton(onClick = onAllClick, modifier = Modifier.semantics { contentDescription = allDescription }) {
                Text(stringResource(R.string.migration_source_all))
            }
        },
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = stringResource(R.string.migration_source_count, group.displayName, group.works.size),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
