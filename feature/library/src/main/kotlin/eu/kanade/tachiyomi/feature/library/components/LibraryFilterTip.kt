package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.ui.components.TachiTipCard
import eu.kanade.tachiyomi.feature.library.R

const val LIBRARY_FILTER_TIP_TAG = "library_filter_tip"

/** J2K's first-run tip pointing at the tab of [kind], whose icon opens the filters. */
@Composable
internal fun LibraryFilterTip(
    kind: MediaKind,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val text =
        when (kind) {
            MediaKind.MANGA -> R.string.library_filter_tip
            MediaKind.NOVEL -> R.string.library_filter_tip_novels
        }

    TachiTipCard(
        text = stringResource(text),
        onDismiss = onDismiss,
        modifier = modifier.testTag(LIBRARY_FILTER_TIP_TAG),
    )
}

@Preview(widthDp = 360)
@Composable
private fun LibraryFilterTipPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryFilterTip(kind = MediaKind.MANGA, onDismiss = {})
    }
}
