package eu.kanade.tachiyomi.feature.extensions.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.RepoCheck
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.RepoKind
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/** A store: its name, or its URL until it was read, how that went, and a ⋮ with all it can do. A press edits it. */
@Composable
internal fun RepoRow(
    repo: RepoInfo,
    onEvent: (ReposEvent) -> Unit,
    onOpen: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val editLabel = stringResource(UiR.string.ui_edit)

    TachiCompactRow(
        title = repo.title,
        summary = status(repo),
        icon = {
            Box(modifier = Modifier.size(TachiSourceIconSize), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_store_24dp),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        modifier =
            modifier.clickable(onClickLabel = editLabel, role = Role.Button) {
                onEvent(ReposEvent.EditClicked(repo))
            },
        isProblem = repo.isEnabled && repo.check == RepoCheck.Failed,
        isOff = !repo.isEnabled,
    ) {
        RepoMenu(repo = repo, onEvent = onEvent, onOpen = onOpen)
    }
}

// A switched off store is not read, so its last read says nothing. One not read yet shows where it is.
@Composable
@ReadOnlyComposable
private fun status(repo: RepoInfo): String {
    val check = repo.check
    val plural = if (repo.kind == RepoKind.PLUGIN) R.plurals.repos_plugin_count else R.plurals.repos_extension_count

    return when {
        !repo.isEnabled -> stringResource(R.string.repos_disabled)
        check is RepoCheck.Read -> pluralStringResource(id = plural, count = check.count, check.count)
        check == RepoCheck.Failed -> stringResource(R.string.repos_check_failed)
        else -> stringResource(R.string.repos_unread)
    }
}

@Composable
private fun RepoMenu(
    repo: RepoInfo,
    onEvent: (ReposEvent) -> Unit,
    onOpen: (String) -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }

    // The menu closes before the entry acts, so nothing comes back to an open menu.
    val pick = { action: () -> Unit ->
        isOpen = false
        action()
    }

    Box {
        TachiIconButton(
            icon = Icons.Default.MoreVert,
            contentDescription = stringResource(R.string.repos_options, repo.title),
            onClick = { isOpen = true },
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        TachiDropdownMenu(expanded = isOpen, onDismissRequest = { isOpen = false }) {
            RepoMenuItem(
                label = UiR.string.ui_edit,
                icon = R.drawable.ic_edit_24dp,
                onClick = { pick { onEvent(ReposEvent.EditClicked(repo)) } },
            )

            if (repo.isSwitchable) {
                RepoMenuItem(
                    label = if (repo.isEnabled) R.string.repos_disable else R.string.repos_enable,
                    icon = if (repo.isEnabled) R.drawable.ic_eye_off_24dp else R.drawable.ic_eye_24dp,
                    onClick = { pick { onEvent(ReposEvent.EnabledToggled(repo)) } },
                )
            }

            TachiMenuDivider()
            RepoMenuItem(
                label = R.string.repos_website,
                icon = R.drawable.ic_open_in_webview_24dp,
                onClick = { pick { onOpen(repo.website ?: repo.url) } },
            )

            repo.discordUrl?.let { discord ->
                RepoMenuItem(
                    label = R.string.repos_discord,
                    icon = R.drawable.ic_discord_24dp,
                    onClick = { pick { onOpen(discord) } },
                )
            }

            TachiMenuDivider()
            TachiMenuAction(
                label = stringResource(UiR.string.ui_remove),
                icon = painterResource(R.drawable.ic_delete_24dp),
                isDestructive = true,
                onClick = { pick { onEvent(ReposEvent.RemoveClicked(repo)) } },
            )
        }
    }
}

@Composable
private fun RepoMenuItem(
    @StringRes label: Int,
    @DrawableRes icon: Int,
    onClick: () -> Unit,
) {
    TachiMenuAction(label = stringResource(label), icon = painterResource(icon), onClick = onClick)
}
