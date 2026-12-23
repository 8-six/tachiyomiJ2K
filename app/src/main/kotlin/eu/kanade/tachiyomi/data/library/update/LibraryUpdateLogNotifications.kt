package eu.kanade.tachiyomi.data.library.update

import android.app.Notification
import android.app.PendingIntent
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkipReason
import java.io.File
import java.io.IOException

private const val SKIPPED_HELP_URL = "https://mihon.app/docs/faq/library#why-is-my-global-update-skipping-entries"
private const val WARNING_HELP_URL =
    "https://mihon.app/docs/faq/library#why-am-i-warned-about-large-bulk-updates-and-downloads"
private const val WARNING_TIMEOUT_MILLIS = 30_000L
private const val TAG = "LibraryUpdate"

/**
 * J2K's error and skipped logs: the titles under each reason, in a file of the cache the user can open. Null when it
 * can't be written, and then the notification goes without its button.
 */
internal fun Context.writeUpdateLog(
    name: String,
    titlesByReason: Map<String, List<String>>,
): Uri? =
    try {
        val folder = File(cacheDir, "logs").apply { mkdirs() }
        val file = File(folder, "tachiyomi_update_$name.txt")

        file.bufferedWriter().use { writer ->
            for ((reason, titles) in titlesByReason) {
                writer.appendLine("! $reason")
                titles.forEach { title -> writer.appendLine("  - $title") }
            }
        }

        FileProvider.getUriForFile(this, "$packageName.files", file)
    } catch (error: IOException) {
        Log.w(TAG, "Cannot write the update log", error)
        null
    }

// Android 12 lets no receiver open an activity from a notification, so the button opens the chooser itself.
internal fun Context.openLogIntent(log: Uri): PendingIntent {
    val view =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(log, "text/plain")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)

    view.clipData = ClipData.newRawUri(null, log)

    return PendingIntent.getActivity(
        this,
        log.hashCode(),
        Intent.createChooser(view, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

private fun Context.skipReason(reason: LibraryUpdateSkipReason): String =
    getString(
        when (reason) {
            LibraryUpdateSkipReason.COMPLETED -> R.string.library_update_skipped_completed
            LibraryUpdateSkipReason.HAS_UNREAD -> R.string.library_update_skipped_unread
            LibraryUpdateSkipReason.NOT_STARTED -> R.string.library_update_skipped_not_started
            LibraryUpdateSkipReason.NOT_ALWAYS_UPDATED -> R.string.library_update_skipped_strategy
        },
    )

/** J2K's notification of the works the restrictions left out, with "Open log" and "Learn why". */
internal fun Context.skippedNotification(
    skips: List<LibraryUpdateSkip>,
    isHidden: Boolean,
): Notification {
    val title = resources.getQuantityString(R.plurals.library_update_skipped_title, skips.size, skips.size)
    val help =
        PendingIntent.getActivity(
            this,
            0,
            Intent(Intent.ACTION_VIEW, SKIPPED_HELP_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    val log =
        writeUpdateLog(
            name = "skipped",
            titlesByReason =
                skips.groupBy(
                    keySelector = { skip -> skipReason(skip.reason) },
                    valueTransform = { skip -> skip.work.title },
                ),
        )
    val builder =
        NotificationCompat
            .Builder(this, LIBRARY_SKIPPED_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
            .setContentTitle(title)
            .setContentText(getString(R.string.library_update_skipped_tap))
            .setContentIntent(help)
            .setAutoCancel(true)

    if (!isHidden) {
        builder.setStyle(
            NotificationCompat.BigTextStyle().bigText(skips.joinToString("\n") { skip -> skip.work.title.chopTitle() }),
        )
    }

    log?.let { uri -> builder.addAction(0, getString(R.string.library_update_open_log), openLogIntent(uri)) }
    builder.addAction(0, getString(R.string.library_update_learn_why), help)

    return builder.build()
}

/** J2K's large update warning: gone after half a minute, and a tap explains it. */
internal fun Context.largeUpdateNotification(): Notification {
    val text = getString(R.string.library_update_large_warning)
    val help =
        PendingIntent.getActivity(
            this,
            0,
            Intent(Intent.ACTION_VIEW, WARNING_HELP_URL.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    return NotificationCompat
        .Builder(this, LIBRARY_PROGRESS_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
        .setContentTitle(getString(R.string.download_warning_title))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(help)
        .setTimeoutAfter(WARNING_TIMEOUT_MILLIS)
        .build()
}
