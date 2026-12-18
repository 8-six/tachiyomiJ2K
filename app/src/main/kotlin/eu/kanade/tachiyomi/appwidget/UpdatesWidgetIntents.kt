package eu.kanade.tachiyomi.appwidget

import android.content.Context
import android.content.Intent
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.ui.main.EXTRA_ENTRY_PATH
import eu.kanade.tachiyomi.ui.main.EXTRA_SOURCE_ID
import eu.kanade.tachiyomi.ui.main.MainActivity
import eu.kanade.tachiyomi.ui.main.SHORTCUT_MANGA
import eu.kanade.tachiyomi.ui.main.SHORTCUT_RECENTLY_UPDATED

/** Opens the work through the same deep link as J2K's widget and shortcuts. */
fun updatesWidgetEntryIntent(
    context: Context,
    key: WorkKey,
): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(SHORTCUT_MANGA)
        .putExtra(EXTRA_SOURCE_ID, key.sourceId)
        .putExtra(EXTRA_ENTRY_PATH, key.path)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        // Intents that differ only in extras share one PendingIntent, so each cover gets its own category.
        // https://issuetracker.google.com/issues/238793260
        .addCategory("${key.sourceId}:${key.path}")

fun updatesWidgetUpdatesIntent(context: Context): Intent =
    Intent(context, MainActivity::class.java)
        .setAction(SHORTCUT_RECENTLY_UPDATED)
        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
