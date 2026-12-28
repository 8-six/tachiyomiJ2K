package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K asks before a page replaces the cover, since the old custom cover is lost. */
@Composable
internal fun PageCoverDialog(
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiAlertDialog(
        onDismissRequest = { onEvent(MangaReaderEvent.CoverPromptDismissed) },
        title = { Text(text = stringResource(R.string.manga_reader_use_image_as_cover)) },
        confirmButton = {
            TachiTextButton(onClick = { onEvent(MangaReaderEvent.CoverConfirmed) }) {
                Text(text = stringResource(UiR.string.ui_ok))
            }
        },
        modifier = modifier,
        dismissButton = {
            TachiTextButton(onClick = { onEvent(MangaReaderEvent.CoverPromptDismissed) }) {
                Text(text = stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

@Preview
@Composable
private fun PageCoverDialogPreview() {
    TachiTheme(dynamicColor = false) {
        PageCoverDialog(onEvent = {})
    }
}
