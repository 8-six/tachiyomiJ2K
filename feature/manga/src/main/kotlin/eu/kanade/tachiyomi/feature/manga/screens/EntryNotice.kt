package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState

/** Something the app has to say as the page opens, such as the migration that led here. */
@Immutable
data class EntryNotice(
    val text: String,
    val actionLabel: String,
    val onAction: () -> Unit,
    /** The notice left the screen, by itself or by its button. */
    val onShow: () -> Unit,
)

@Composable
internal fun EntryNoticeEffect(
    notice: EntryNotice?,
    host: SnackbarHostState,
) {
    val latest by rememberUpdatedState(notice)

    LaunchedEffect(notice?.text) {
        if (notice != null) {
            val result =
                host.showSnackbar(
                    message = notice.text,
                    actionLabel = notice.actionLabel,
                    duration = SnackbarDuration.Long,
                )

            latest?.run {
                onShow()

                if (result == SnackbarResult.ActionPerformed) onAction()
            }
        }
    }
}
