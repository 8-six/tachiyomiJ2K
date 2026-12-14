package eu.kanade.tachiyomi.extension.update

import eu.kanade.tachiyomi.extension.AvailableExtension

interface ExtensionUpdateNotifier {
    /** Returns true when the notification was posted, false when the user or the system does not allow it. */
    fun notify(updates: List<AvailableExtension>): Boolean
}
