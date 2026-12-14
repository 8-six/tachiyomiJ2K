package eu.kanade.tachiyomi.extension.update

import android.content.res.Resources
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.extension.AvailableExtension

/** The collapsed text: the name of a single extension, or the count of several. */
fun Resources.extensionUpdateSummary(updates: List<AvailableExtension>): String =
    if (updates.size == 1) {
        getString(R.string.extension_update_notification_single, updates.single().name)
    } else {
        getQuantityString(R.plurals.extension_update_notification_summary, updates.size, updates.size)
    }

/** The expanded text: one extension name per line. */
fun extensionUpdateNames(updates: List<AvailableExtension>): String = updates.joinToString("\n") { it.name }
