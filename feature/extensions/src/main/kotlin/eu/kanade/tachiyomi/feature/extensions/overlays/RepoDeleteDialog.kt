package eu.kanade.tachiyomi.feature.extensions.overlays

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.RepoInfo
import eu.kanade.tachiyomi.feature.extensions.state.ReposEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val REPO_DELETE_CONFIRM_TAG = "repo_delete_confirm"

/** J2K's "Delete repo" confirmation, named by the repository's name or URL. */
@Composable
internal fun RepoDeleteDialog(
    repo: RepoInfo,
    onEvent: (ReposEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(ReposEvent.RemoveDismissed) },
        modifier = modifier,
        title = { Text(text = stringResource(R.string.repos_delete_title)) },
        text = { Text(text = stringResource(R.string.repos_delete_message, repo.title)) },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(ReposEvent.RemoveConfirmed) },
                modifier = Modifier.testTag(REPO_DELETE_CONFIRM_TAG),
            ) {
                Text(text = stringResource(UiR.string.ui_remove))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(ReposEvent.RemoveDismissed) }) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}
