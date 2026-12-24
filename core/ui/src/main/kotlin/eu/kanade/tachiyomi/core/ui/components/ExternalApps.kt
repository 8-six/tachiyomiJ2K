package eu.kanade.tachiyomi.core.ui.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import eu.kanade.tachiyomi.core.ui.R

/** The platform's link opener, which says so instead of throwing when no app opens the link. */
@Composable
fun rememberLinkHandler(): UriHandler {
    val context = LocalContext.current
    val platform = LocalUriHandler.current

    return remember(context, platform) {
        object : UriHandler {
            override fun openUri(uri: String) {
                try {
                    platform.openUri(uri)
                } catch (_: IllegalArgumentException) {
                    context.notify(R.string.ui_no_link_app)
                }
            }
        }
    }
}

/** Runs [launch], which opens a system picker, and says so when the system has none, as J2K. */
fun Context.launchPicker(launch: () -> Unit) {
    try {
        launch()
    } catch (_: ActivityNotFoundException) {
        notify(R.string.ui_no_file_picker)
    }
}

private fun Context.notify(
    @StringRes message: Int,
) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()
