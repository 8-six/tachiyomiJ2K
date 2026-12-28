package eu.kanade.tachiyomi.feature.reader.novel.overlays

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import eu.kanade.tachiyomi.feature.reader.novel.R
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelImageOutcome
import eu.kanade.tachiyomi.core.ui.R as UiR

/** Says whether the illustration was saved, or opens the share sheet for it. */
@Composable
internal fun NovelImageOutcomeEffect(
    outcome: NovelImageOutcome?,
    onShow: () -> Unit,
) {
    val context = LocalContext.current
    val currentOnShow by rememberUpdatedState(onShow)

    SideEffect(outcome) {
        if (outcome != null) {
            context.present(outcome)
            currentOnShow()
        }
    }
}

private fun Context.present(outcome: NovelImageOutcome) {
    when (outcome) {
        NovelImageOutcome.Saved -> {
            toast(R.string.novel_reader_image_saved)
        }

        NovelImageOutcome.Failed -> {
            toast(R.string.novel_reader_image_failed)
        }

        is NovelImageOutcome.ReadyToShare -> {
            val stream = outcome.uri.toUri()
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType("image/*")
                    .putExtra(Intent.EXTRA_STREAM, stream)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    .apply { clipData = ClipData.newRawUri(null, stream) }

            try {
                startActivity(Intent.createChooser(send, getString(UiR.string.ui_share)))
            } catch (_: ActivityNotFoundException) {
                toast(R.string.novel_reader_image_failed)
            }
        }
    }
}

private fun Context.toast(message: Int) {
    Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
