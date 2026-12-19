package eu.kanade.tachiyomi.feature.downloads.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.feature.downloads.R

const val DOWNLOADS_TUTORIAL_TAG = "downloads_swipe_tutorial"

/** J2K's swipe tip at the top of the queue; swiping it either way dismisses it for good. */
@Composable
internal fun DownloadSwipeTutorial(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val swipeState = rememberSwipeToDismissBoxState()

    SwipeToDismissBox(
        state = swipeState,
        modifier = modifier.testTag(DOWNLOADS_TUTORIAL_TAG),
        onDismiss = { onDismiss() },
        backgroundContent = {},
    ) {
        Surface(
            color = MaterialTheme.colorScheme.secondaryContainer,
            shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = 8.dp),
        ) {
            Text(
                text = stringResource(R.string.downloads_swipe_tutorial),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(16.dp),
            )
        }
    }
}
