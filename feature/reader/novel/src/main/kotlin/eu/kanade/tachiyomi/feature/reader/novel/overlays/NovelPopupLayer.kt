package eu.kanade.tachiyomi.feature.reader.novel.overlays

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelPopup

/** The footnote, the external link to confirm, or the illustration shown full screen. */
@Composable
internal fun NovelPopupLayer(
    popup: NovelPopup,
    onDismiss: () -> Unit,
) {
    when (popup) {
        is NovelPopup.Footnote -> {
            AlertDialog(
                onDismissRequest = onDismiss,
                title = { Text(stringResource(R.string.novel_reader_note)) },
                text = { Text(text = popup.text, modifier = Modifier.verticalScroll(rememberScrollState())) },
                confirmButton = {
                    TextButton(onClick = onDismiss) { Text(stringResource(R.string.novel_reader_close)) }
                },
            )
        }

        is NovelPopup.ExternalLink -> {
            ExternalLinkDialog(url = popup.url, onDismiss = onDismiss)
        }

        is NovelPopup.Image -> {
            Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
                AsyncImage(
                    model = popup.source,
                    contentDescription = popup.description,
                    contentScale = ContentScale.Fit,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black)
                            .clickable(onClickLabel = stringResource(R.string.novel_reader_close), onClick = onDismiss),
                )
            }
        }
    }
}

@Composable
private fun ExternalLinkDialog(
    url: String,
    onDismiss: () -> Unit,
) {
    val uriHandler = LocalUriHandler.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.novel_reader_open_link)) },
        text = { Text(url) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    // The platform's view intent picks the browser, as the other screens' links do.
                    uriHandler.openUri(url)
                },
            ) {
                Text(stringResource(R.string.novel_reader_open))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.novel_reader_cancel)) } },
    )
}
