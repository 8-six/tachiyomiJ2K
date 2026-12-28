package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.rememberLinkHandler
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPopup
import eu.kanade.tachiyomi.core.ui.R as UiR

/** The footnote, the external link to confirm, or the illustration shown full screen. */
@Composable
internal fun NovelPopupLayer(
    popup: NovelPopup,
    onDismiss: () -> Unit,
    onExport: (source: String, isShare: Boolean) -> Unit,
) {
    when (popup) {
        is NovelPopup.Footnote -> {
            TachiAlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.novel_reader_note)) },
                text = { Text(text = popup.text, modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = {
                    TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_close)) }
                },
            )
        }

        is NovelPopup.ExternalLink -> {
            ExternalLinkDialog(url = popup.url, onDismiss = onDismiss)
        }

        is NovelPopup.Image -> {
            NovelImageViewer(
                source = popup.source,
                description = popup.description,
                onDismiss = onDismiss,
                onExport = { isShare -> onExport(popup.source, isShare) },
            )
        }
    }
}

@Composable
private fun ExternalLinkDialog(
    url: String,
    onDismiss: () -> Unit,
) {
    val uriHandler = rememberLinkHandler()

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.novel_reader_open_link)) },
        text = { Text(url) },
        confirmButton = {
            TachiTextButton(
                onClick = {
                    onDismiss()
                    // The platform's view intent picks the browser, as the other screens' links do.
                    uriHandler.openUri(url)
                },
            ) {
                Text(stringResource(R.string.novel_reader_open))
            }
        },
        dismissButton = { TachiTextButton(onClick = onDismiss) { Text(stringResource(UiR.string.ui_cancel)) } },
    )
}
