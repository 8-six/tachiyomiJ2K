package eu.kanade.tachiyomi.data.library.update

import android.app.Application
import android.app.Notification
import android.content.Context
import android.content.pm.ServiceInfo
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.ForegroundInfo
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateFailure
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateNewChapters
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateProgress
import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateSkip
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val NEW_CHAPTERS_SUMMARY_ID = 4202
private const val NEW_CHAPTERS_GROUP = "eu.kanade.tachiyomi.NEW_CHAPTERS"

@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
class AndroidLibraryUpdateNotifier(
    private val context: Application,
    private val preferences: Preferences,
) : LibraryUpdateNotifier {
    private val throttle = NotificationThrottle(PROGRESS_INTERVAL_MS, SystemClock::elapsedRealtime)

    override fun foregroundInfo(): ForegroundInfo {
        createLibraryUpdateChannels(context)

        return ForegroundInfo(
            PROGRESS_NOTIFICATION_ID,
            progressBuilder().setProgress(0, 0, true).build(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
        )
    }

    override fun showProgress(progress: LibraryUpdateProgress) {
        val manager = NotificationManagerCompat.from(context)

        if (!throttle.allows() || !context.canPostNotifications(manager)) return

        createLibraryUpdateChannels(context)

        val titles = progress.current.joinToString(", ") { work -> work.title }
        val title = context.getString(R.string.library_update_progress_title, progress.done, progress.total)
        val builder =
            progressBuilder()
                .setContentTitle(title)
                .setProgress(progress.total, progress.done, false)

        if (!isContentHidden() && titles.isNotEmpty()) builder.setContentText(titles)

        manager.notifySafely(id = PROGRESS_NOTIFICATION_ID, notification = builder.build())
    }

    override fun dismissProgress() {
        throttle.reset()
        NotificationManagerCompat.from(context).cancel(PROGRESS_NOTIFICATION_ID)
    }

    override fun showNewChapters(updates: List<LibraryUpdateNewChapters>) {
        val manager = NotificationManagerCompat.from(context)

        if (updates.isEmpty() || !context.canPostNotifications(manager)) return

        createLibraryUpdateChannels(context)

        val isHidden = isContentHidden()

        manager.notifySafely(id = NEW_CHAPTERS_SUMMARY_ID, notification = newChaptersSummary(updates, isHidden))

        if (!isHidden) {
            for (update in updates) {
                manager.notifySafely(id = newChaptersId(update.work.key), notification = newChapters(update))
            }
        }
    }

    override fun showFailures(failures: List<LibraryUpdateFailure>) {
        val manager = NotificationManagerCompat.from(context)

        if (failures.isEmpty() || !context.canPostNotifications(manager)) return

        createLibraryUpdateChannels(context)

        val details = context.failureDetails(failures, isContentHidden())
        val title =
            context.resources.getQuantityString(R.plurals.library_update_errors_title, failures.size, failures.size)
        val unknown = context.getString(R.string.library_update_error_unknown)
        val log =
            context.writeUpdateLog(
                name = "errors",
                titlesByReason =
                    failures.groupBy(
                        keySelector = { failure -> failure.reason.ifBlank { unknown } },
                        valueTransform = { failure -> failure.work.title },
                    ),
            )
        val builder =
            NotificationCompat
                .Builder(context, LIBRARY_ERROR_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(title)
                .setContentText(details)
                .setStyle(NotificationCompat.BigTextStyle().bigText(details))
                // J2K's tap and button open the log.
                .setContentIntent(log?.let(context::openLogIntent) ?: context.openUpdatesIntent())
                .setCategory(NotificationCompat.CATEGORY_ERROR)
                .setAutoCancel(true)

        log?.let { uri ->
            builder.addAction(0, context.getString(R.string.library_update_open_log), context.openLogIntent(uri))
        }

        manager.notifySafely(id = ERROR_NOTIFICATION_ID, notification = builder.build())
    }

    override fun warnLargeUpdate() {
        val manager = NotificationManagerCompat.from(context)

        if (!context.canPostNotifications(manager)) return

        createLibraryUpdateChannels(context)
        manager.notifySafely(id = SIZE_WARNING_NOTIFICATION_ID, notification = context.largeUpdateNotification())
    }

    override fun showSkipped(skips: List<LibraryUpdateSkip>) {
        val manager = NotificationManagerCompat.from(context)

        if (skips.isEmpty() || !context.canPostNotifications(manager)) return

        createLibraryUpdateChannels(context)
        val notification = context.skippedNotification(skips = skips, isHidden = isContentHidden())

        manager.notifySafely(id = SKIPPED_NOTIFICATION_ID, notification = notification)
    }

    private fun progressBuilder(): NotificationCompat.Builder =
        NotificationCompat
            .Builder(context, LIBRARY_PROGRESS_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
            .setContentTitle(context.getString(R.string.library_update_progress_generic))
            .setContentIntent(context.openUpdatesIntent())
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .addAction(0, context.getString(UiR.string.ui_cancel), context.libraryUpdateCancelIntent())

    private fun newChaptersSummary(
        updates: List<LibraryUpdateNewChapters>,
        isHidden: Boolean,
    ): Notification {
        val builder =
            NotificationCompat
                .Builder(context, NEW_CHAPTERS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(context.getString(R.string.library_update_new_chapters_title))
                .setContentIntent(context.openUpdatesIntent())
                .setGroup(NEW_CHAPTERS_GROUP)
                .setGroupSummary(true)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
                .setAutoCancel(true)

        when {
            updates.size > 1 -> {
                builder.setContentText(
                    context.resources.getQuantityString(
                        R.plurals.library_update_new_chapters_works,
                        updates.size,
                        updates.size,
                    ),
                )

                if (!isHidden) {
                    builder.setStyle(
                        NotificationCompat.BigTextStyle().bigText(
                            updates.joinToString("\n") { update -> update.work.title.chopTitle() },
                        ),
                    )
                }
            }

            !isHidden -> {
                val work = updates.single().work

                builder.setContentText(work.title.chopTitle())
            }
        }

        return builder.build()
    }

    private fun newChapters(update: LibraryUpdateNewChapters): Notification {
        val names = context.newChapterNames(update)
        val builder =
            NotificationCompat
                .Builder(context, NEW_CHAPTERS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tachi_monochrome_launcher)
                .setContentTitle(update.work.title)
                .setContentText(names)
                .setStyle(NotificationCompat.BigTextStyle().bigText(names))
                .setGroup(NEW_CHAPTERS_GROUP)
                .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_SUMMARY)
                .setAutoCancel(true)

        // J2K opens the first new chapter, and offers to mark them read or to see the work's chapters.
        builder.setContentIntent(context.openNewChapterIntent(update))
        builder.addAction(
            0,
            context.getString(R.string.library_update_mark_as_read),
            context.markNewChaptersReadIntent(update),
        )
        builder.addAction(
            0,
            context.getString(R.string.library_update_view_chapters),
            context.viewChaptersIntent(update),
        )

        return builder.build()
    }

    private fun isContentHidden(): Boolean = preferences.hideNotificationContent().get()

    private companion object {
        const val PROGRESS_NOTIFICATION_ID = 4200
        const val ERROR_NOTIFICATION_ID = 4201
        const val SKIPPED_NOTIFICATION_ID = 4203
        const val SIZE_WARNING_NOTIFICATION_ID = 4204
        const val PROGRESS_INTERVAL_MS = 500L
    }
}

internal fun newChaptersId(key: WorkKey): Int = key.hashCode()

/** Removes a work's notification, and the group's summary once it was the last one, as J2K does. */
internal fun Context.dismissNewChapters(key: WorkKey) {
    val manager = NotificationManagerCompat.from(this)

    manager.cancel(newChaptersId(key))

    val rest =
        manager.activeNotifications.filter { shown ->
            shown.notification.group == NEW_CHAPTERS_GROUP && shown.id != newChaptersId(key)
        }

    if (rest.all { shown -> shown.id == NEW_CHAPTERS_SUMMARY_ID }) manager.cancel(NEW_CHAPTERS_SUMMARY_ID)
}
