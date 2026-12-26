package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.trailingIconEdge
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.RepoCheck
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind

const val REPO_ADD_TAG = "repo_add"
const val REPO_TOGGLE_TAG = "repo_toggle"

private const val DISABLED_ALPHA = 0.5f
private const val SCHEME_END = "://"

// The globe takes the place of an extension's icon, so the texts of both lists start at one line.
private val GlobeEdge = 8.dp
private val GlobeSlot = 32.dp

/** J2K's first row, "Add store". */
@Composable
internal fun RepoAddRow(
    kind: RepoKind,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    TachiListItem(
        modifier = modifier.clickable(role = Role.Button, onClick = onClick).testTag(REPO_ADD_TAG),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        startEdge = spacing.scaled(GlobeEdge),
        leadingContent = {
            Box(
                modifier = Modifier.size(GlobeSlot),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
        },
    ) {
        Text(
            text = stringResource(if (kind == RepoKind.PLUGIN) R.string.repos_add_plugin else R.string.repos_add),
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

/**
 * J2K's store row: the globe opens the store's page, the name or URL (struck through when off), then Discord and
 * the switch. A press edits the URL; the edit dialog also deletes it.
 */
@Composable
internal fun RepoRow(
    repo: RepoInfo,
    onClick: () -> Unit,
    onToggle: () -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editLabel =
        stringResource(if (repo.kind == RepoKind.PLUGIN) R.string.repos_edit_plugin else R.string.repos_edit)
    val spacing = LocalTachiSpacing.current

    TachiListItem(
        modifier = modifier.clickable(onClickLabel = editLabel, role = Role.Button, onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Box(modifier = Modifier.size(GlobeSlot), contentAlignment = Alignment.Center) {
                TachiIconButton(
                    icon = ImageVector.vectorResource(R.drawable.ic_open_in_webview_24dp),
                    contentDescription = stringResource(R.string.repos_website, repo.title),
                    onClick = { onOpen(repo.website ?: repo.url) },
                    modifier = Modifier.wrapContentSize(unbounded = true),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        startEdge = spacing.scaled(GlobeEdge),
        endEdge = spacing.trailingIconEdge,
        supportingContent = { RepoSupportingText(repo) },
        trailingContent = { RepoActions(repo = repo, onToggle = onToggle, onOpen = onOpen) },
    ) {
        Text(
            text = repo.title,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textDecoration = if (repo.isEnabled) null else TextDecoration.LineThrough,
            modifier = Modifier.alpha(if (repo.isEnabled) 1f else DISABLED_ALPHA),
        )
    }
}

// How its last read went, then its URL when the title is not the URL already. Its end tells two stores of one site
// apart, so a long one is cut in the middle.
@Composable
private fun RepoSupportingText(repo: RepoInfo) {
    val status = status(repo)
    val isUrlShown = repo.title != repo.url

    Column {
        if (status != null) {
            val isFailed = repo.isEnabled && repo.check == RepoCheck.Failed

            Text(
                text = status,
                color = if (isFailed) MaterialTheme.colorScheme.error else Color.Unspecified,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        if (isUrlShown) {
            Text(
                text = repo.url.substringAfter(SCHEME_END),
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
        }
    }
}

// A switched off repository is not read, so its last read says nothing.
@Composable
@ReadOnlyComposable
private fun status(repo: RepoInfo): String? {
    val check = repo.check
    val plural = if (repo.kind == RepoKind.PLUGIN) R.plurals.repos_plugin_count else R.plurals.repos_extension_count

    return when {
        !repo.isEnabled -> stringResource(R.string.repos_disabled)
        check is RepoCheck.Read -> pluralStringResource(id = plural, count = check.count, check.count)
        check == RepoCheck.Failed -> stringResource(R.string.repos_check_failed)
        else -> null
    }
}

@Composable
private fun RepoActions(
    repo: RepoInfo,
    onToggle: () -> Unit,
    onOpen: (String) -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        repo.discordUrl?.let { discord ->
            TachiIconButton(
                icon = ImageVector.vectorResource(R.drawable.ic_discord_24dp),
                contentDescription = stringResource(R.string.repos_discord, repo.title),
                onClick = { onOpen(discord) },
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (repo.isSwitchable) {
            TachiIconButton(
                icon =
                    ImageVector
                        .vectorResource(if (repo.isEnabled) R.drawable.ic_eye_24dp else R.drawable.ic_eye_off_24dp),
                contentDescription =
                    stringResource(
                        if (repo.isEnabled) R.string.repos_disable else R.string.repos_enable,
                    ),
                onClick = onToggle,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.testTag(REPO_TOGGLE_TAG),
            )
        }
    }
}
