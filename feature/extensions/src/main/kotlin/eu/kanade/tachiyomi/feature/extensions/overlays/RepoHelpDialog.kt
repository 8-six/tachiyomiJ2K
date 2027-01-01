package eu.kanade.tachiyomi.feature.extensions.overlays

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R

/** J2K's note on what a repository is and which URL adds one. */
@Composable
internal fun RepoHelpDialog(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = stringResource(R.string.repos_title)) },
        text = { Text(text = stringResource(R.string.repos_info)) },
        confirmButton = {
            TachiTextButton(onClick = onDismiss) { Text(text = stringResource(android.R.string.ok)) }
        },
    )
}
