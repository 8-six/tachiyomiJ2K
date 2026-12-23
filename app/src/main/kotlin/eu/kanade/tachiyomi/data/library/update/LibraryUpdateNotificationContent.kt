package eu.kanade.tachiyomi.data.library.update

import android.Manifest
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.ui.main.ACTION_OPEN_UPDATES
import eu.kanade.tachiyomi.ui.main.EXTRA_CHAPTER_PATH
import eu.kanade.tachiyomi.ui.main.EXTRA_DISMISS_NEW_CHAPTERS
import eu.kanade.tachiyomi.ui.main.EXTRA_ENTRY_PATH
import eu.kanade.tachiyomi.ui.main.EXTRA_SOURCE_ID
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.main.SHORTCUT_MANGA

private const val MAX_CHAPTERS = 5
private const val TITLE_MAX_LENGTH = 45

internal fun String.chopTitle(): String = if (length > TITLE_MAX_LENGTH) take(TITLE_MAX_LENGTH - 1) + "…" else this

/** The first chapter names of one work, then a count of the rest, as J2K's per-work notification lists them. */
internal fun Context.newChapterNames(titles: List<String>): String {
    if (titles.size <= MAX_CHAPTERS) return titles.joinToString(", ")

    val more = titles.size - (MAX_CHAPTERS - 1)

    return getString(
        R.string.library_update_chapters_and_more,
        titles.take(MAX_CHAPTERS - 1).joinToString(", "),
        resources.getQuantityString(R.plurals.library_update_more_chapters, more, more),
    )
}

// Hidden content keeps the reasons, which name no work, so the user still learns what went wrong.
internal fun Context.failureDetails(
    failures: List<LibraryUpdateFailure>,
    isHidden: Boolean,
): String {
    val unknown = getString(R.string.library_update_error_unknown)

    return if (isHidden) {
        failures.map { failure -> failure.reason.ifBlank { unknown } }.distinct().joinToString("\n")
    } else {
        failures.joinToString("\n") { failure ->
            getString(
                R.string.library_update_error_line,
                failure.work.title.chopTitle(),
                failure.reason.ifBlank { unknown },
            )
        }
    }
}

internal fun Context.canPostNotifications(manager: NotificationManagerCompat): Boolean {
    val isPermissionGranted =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    return isPermissionGranted && manager.areNotificationsEnabled()
}

internal fun NotificationManagerCompat.notifySafely(
    id: Int,
    notification: Notification,
) {
    try {
        notify(id, notification)
    } catch (_: SecurityException) {
        // The permission can be revoked between the check and the call.
    }
}

internal fun Context.openUpdatesIntent(): PendingIntent {
    val intent =
        Intent(this, MainActivity::class.java)
            .setAction(ACTION_OPEN_UPDATES)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

    return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

internal fun Context.libraryUpdateCancelIntent(): PendingIntent =
    PendingIntent.getBroadcast(
        this,
        0,
        Intent(this, LibraryUpdateCancelReceiver::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

// PendingIntents that differ only in extras are one; the identifier keeps each work's apart.
private fun Context.entryIntent(
    update: LibraryUpdateNewChapters,
    identifier: String,
): Intent =
    Intent(this, MainActivity::class.java)
        .setAction(SHORTCUT_MANGA)
        .setIdentifier("$identifier/${update.work.key.sourceId}/${update.work.key.path}")
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        .putExtra(EXTRA_SOURCE_ID, update.work.key.sourceId)
        .putExtra(EXTRA_ENTRY_PATH, update.work.key.path)

internal fun Context.openNewChapterIntent(update: LibraryUpdateNewChapters): PendingIntent {
    val intent = entryIntent(update, identifier = "chapter")

    // The paths come in the source's order, newest first, so the last is the first one to read.
    update.chapterPaths.lastOrNull()?.let { path -> intent.putExtra(EXTRA_CHAPTER_PATH, path) }

    return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

internal fun Context.viewChaptersIntent(update: LibraryUpdateNewChapters): PendingIntent {
    val intent = entryIntent(update, identifier = "details").putExtra(EXTRA_DISMISS_NEW_CHAPTERS, true)

    return PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}

internal fun Context.markNewChaptersReadIntent(update: LibraryUpdateNewChapters): PendingIntent {
    val intent =
        Intent(this, NewChaptersReadReceiver::class.java)
            .setIdentifier("read/${update.work.key.sourceId}/${update.work.key.path}")
            .putExtra(EXTRA_SOURCE_ID, update.work.key.sourceId)
            .putExtra(EXTRA_ENTRY_PATH, update.work.key.path)
            .putExtra(EXTRA_CHAPTER_PATHS, update.chapterPaths.toTypedArray())

    return PendingIntent
        .getBroadcast(this, 0, intent, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
}
