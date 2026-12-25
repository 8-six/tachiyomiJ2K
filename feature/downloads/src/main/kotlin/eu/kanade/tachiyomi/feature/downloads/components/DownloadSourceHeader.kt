package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.feature.downloads.R
import eu.kanade.tachiyomi.feature.downloads.state.DownloadSourceGroup

const val DOWNLOADS_FOLDER_TAG = "downloads_choose_folder"

/**
 * J2K's queue header, the first row of the source's card: the source, how many chapters it has and the [handle] that
 * drags it. What stopped all of its chapters is said here once, with [onFolderChoose] when another folder mends it.
 */
@Composable
internal fun DownloadSourceHeader(
    source: DownloadSourceGroup,
    modifier: Modifier = Modifier,
    onFolderChoose: () -> Unit = {},
    handle: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(start = TachiTokens.ListHorizontalMargin, end = TachiTokens.Spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(vertical = LocalTachiSpacing.current.small)) {
            Text(
                text = stringResource(R.string.downloads_section_count, source.name, source.items.size),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )

            source.sharedError?.let { error -> SharedError(text = error) }

            if (source.isFolderMissing) {
                TachiOutlinedButton(
                    onClick = onFolderChoose,
                    modifier = Modifier.padding(top = LocalTachiSpacing.current.small).testTag(DOWNLOADS_FOLDER_TAG),
                ) {
                    Text(text = stringResource(R.string.downloads_choose_folder))
                }
            }
        }

        handle?.invoke()
    }
}

@Composable
private fun SharedError(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
        modifier = Modifier.padding(top = LocalTachiSpacing.current.extraSmall),
    )
}
