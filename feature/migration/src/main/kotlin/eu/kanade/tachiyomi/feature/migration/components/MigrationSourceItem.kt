package eu.kanade.tachiyomi.feature.migration.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.core.ui.components.TachiStackedCovers
import eu.kanade.tachiyomi.core.ui.cover.sourceCover
import eu.kanade.tachiyomi.core.ui.text.languageName
import eu.kanade.tachiyomi.feature.migration.R
import eu.kanade.tachiyomi.feature.migration.state.MigrationSourceGroup

const val MIGRATION_GENERIC_ICON_TAG = "migration_generic_icon"

private const val NOTE_SEPARATOR = " • "

private val ChevronEdge = 12.dp

/** A source with library works: how many, why they need another source or its language, and the first covers. */
@Composable
internal fun MigrationSourceItem(
    group: MigrationSourceGroup,
    iconUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val covers =
        remember(group) { group.works.map { work -> sourceCover(sourceId = work.key.sourceId, url = work.coverUrl) } }

    TachiCompactRow(
        title = group.displayName,
        summary = groupSummary(group),
        icon = { GroupIcon(name = group.name ?: group.savedName, url = iconUrl) },
        isProblem = group.isStale,
        modifier = modifier.clickable(role = Role.Button, onClick = onClick),
    ) {
        TachiStackedCovers(covers = covers)
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = scaled(ChevronEdge)),
        )
    }
}

@Composable
@ReadOnlyComposable
private fun groupSummary(group: MigrationSourceGroup): String {
    val size = group.works.size
    val count = pluralStringResource(id = R.plurals.migration_source_works, count = size, size)
    val notes =
        when {
            !group.isInstalled -> {
                listOf(stringResource(R.string.migration_source_not_installed))
            }

            group.isObsolete -> {
                listOf(stringResource(R.string.migration_source_abandoned))
            }

            else -> {
                listOfNotNull(
                    group.language
                        .takeIf(String::isNotEmpty)
                        ?.let { languageName(it, LocalConfiguration.current.locales[0]) },
                    stringResource(R.string.migration_note_novels).takeIf { group.isNovel },
                )
            }
        }

    return (listOf(count) + notes).joinToString(separator = NOTE_SEPARATOR)
}

private val MigrationSourceGroup.isNovel: Boolean
    get() = works.firstOrNull()?.kind == MediaKind.NOVEL

// A source known only by its id draws the generic extension icon, as J2K does: a digit would read as an icon.
@Composable
private fun GroupIcon(
    name: String?,
    url: String?,
) {
    TachiSourceIcon(
        name = name,
        url = url,
        size = TachiSourceIconSize,
        modifier = if (name == null) Modifier.testTag(MIGRATION_GENERIC_ICON_TAG) else Modifier,
        fallback = if (name == null) painterResource(R.drawable.ic_migration_source_24dp) else null,
    )
}
