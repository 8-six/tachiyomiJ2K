package eu.kanade.tachiyomi.core.ui.components

import android.content.ActivityNotFoundException
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.R

/** J2K's selection "Share": sends [text] to the system share sheet once, and says so with [onDone]. */
@Composable
fun ShareTextEffect(
    text: String?,
    onDone: () -> Unit,
) {
    val context = LocalContext.current
    val title = stringResource(R.string.ui_share)
    val done by rememberUpdatedState(onDone)

    DisposableEffect(text) {
        if (text != null) {
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)

            try {
                context.startActivity(Intent.createChooser(send, title))
            } catch (_: ActivityNotFoundException) {
                // No app can take the text; nothing else to offer.
            }

            done()
        }

        onDispose {}
    }
}
