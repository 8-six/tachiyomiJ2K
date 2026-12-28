package eu.kanade.tachiyomi.feature.settings.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedEvent
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedItems
import eu.kanade.tachiyomi.feature.settings.state.SettingsAdvancedUiState
import eu.kanade.tachiyomi.core.ui.R as UiR

/** J2K's first rows of Settings > Advanced: Dump crash logs and Debug info. */
@Composable
internal fun SettingsAdvancedDebugRows(
    state: SettingsAdvancedUiState,
    onEvent: (SettingsAdvancedEvent) -> Unit,
    highlightKey: String? = null,
) {
    val marks = remember(highlightKey) { SettingsMarks(highlightKey = highlightKey) }
    val dumpSummary =
        if (state.isDumpingLogs) {
            stringResource(R.string.dumping_crash_logs)
        } else {
            stringResource(R.string.saves_error_logs)
        }

    SettingsActionRow(
        item = SettingsAdvancedItems.dumpCrashLogs,
        onClick = { onEvent(SettingsAdvancedEvent.DumpLogsRequested) },
        marks = marks,
        summary = dumpSummary,
    )
    SettingsActionRow(
        item = SettingsAdvancedItems.debugInfo,
        onClick = { onEvent(SettingsAdvancedEvent.DebugInfoOpened) },
        marks = marks,
    )
}

/** Opens the share sheet for a dumped log once, as J2K's shareLogs: a text file the chooser's app may read. */
@Composable
internal fun DebugLogShareEffect(
    sharedLog: String?,
    onEvent: (SettingsAdvancedEvent) -> Unit,
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val currentOnEvent by rememberUpdatedState(onEvent)

    DisposableEffect(sharedLog) {
        sharedLog?.let { log ->
            val uri = log.toUri()
            val send =
                Intent(Intent.ACTION_SEND)
                    .setType("text/plain")
                    .putExtra(Intent.EXTRA_STREAM, uri)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

            // The clip carries the read grant to the app the user picks in the chooser.
            send.clipData = ClipData.newRawUri(null, uri)
            currentOnEvent(SettingsAdvancedEvent.LogShared)

            try {
                context.startActivity(Intent.createChooser(send, resources.getString(UiR.string.ui_share)))
            } catch (_: ActivityNotFoundException) {
                // A device with no app that takes a file still has the log in the app's cache; nothing to show.
            }
        }

        onDispose {}
    }
}
