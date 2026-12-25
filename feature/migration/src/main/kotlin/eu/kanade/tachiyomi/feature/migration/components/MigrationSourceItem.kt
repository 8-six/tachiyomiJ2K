package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.clickable
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceGroup

const val MIGRATION_GENERIC_ICON_TAG = "migration_generic_icon"

private val IconSize = 32.dp

// What the row leaves at the side of its icon, as the extensions beside this page do.
private val IconRoom = 8.dp

/**
 * J2K's `SourceHolder`: the source icon, "Name (count)", the language or a red "not installed" (with a red "ORPHANED"
 * after the language for an obsolete source), and an "All" button.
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

    TachiListItem(
        // A source that is not installed has no icon of its own, and a letter of its name or id would read as one.
        leadingContent = { GroupIcon(name = group.displayName.takeIf { group.isInstalled }, url = iconUrl) },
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

                group.isObsolete -> {
                    {
                        LanguageWithOrphanedLabel(
                            language = group.language.takeIf(String::isNotEmpty)?.let { languageName(it, locale) },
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
        startEdge = LocalTachiSpacing.current.scaled(IconRoom),
        endEdge = LocalTachiSpacing.current.trailingIconEdge,
        trailingContent = {
            TachiTextButton(
                onClick = onAllClick,
                modifier = Modifier.semantics { contentDescription = allDescription },
            ) {
                Text(stringResource(R.string.migration_source_all))
            }
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(
            text = stringResource(R.string.migration_source_count, group.displayName, group.works.size),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

// J2K's spacing and color: the language, two spaces, then an upper-case "ORPHANED" in the error color.
@Composable
private fun LanguageWithOrphanedLabel(language: String?) {
    val locale = LocalConfiguration.current.locales[0]
    val orphaned = stringResource(R.string.migration_source_orphaned).uppercase(locale)
    val errorColor = MaterialTheme.colorScheme.error
    val text =
        buildAnnotatedString {
            if (language != null) append("$language  ")

            withStyle(SpanStyle(color = errorColor)) { append(orphaned) }
        }

    Text(text = text)
}

// J2K's `SourceHolder` icon: a source that is no longer installed draws the generic extension icon.
@Composable
private fun GroupIcon(
    name: String?,
    url: String?,
) {
    val generic = ImageVector.vectorResource(R.drawable.ic_migration_source_24dp)

    TachiSourceIcon(
        name = name,
        url = url,
        size = IconSize,
        modifier = if (name == null) Modifier.testTag(MIGRATION_GENERIC_ICON_TAG) else Modifier,
        fallback = if (name == null) rememberVectorPainter(generic) else null,
    )
}
