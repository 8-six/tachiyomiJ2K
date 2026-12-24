package eu.kanade.tachiyomi.data.notification

import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.download.DownloadManager
import eu.kanade.tachiyomi.core.download.hasPending
import eu.kanade.tachiyomi.core.preferences.Preference
import eu.kanade.tachiyomi.core.preferences.Preferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.take

/**
 * When J2K asks for the notification permission of Android 13: once, as soon as there is something to notify about (a
 * library to update or a download), and again when the user turns on an automatic update or backup.
 */
@Inject
class NotificationPermission(
    private val library: LibraryRepository,
    private val downloads: DownloadManager,
    private val preferences: Preferences,
) {
    /** True asks again although the prompt was shown before, as J2K's `showAnyway`. */
    fun needs(): Flow<Boolean> =
        merge(
            library
                .getLibraryKeysStream()
                .filter { keys -> keys.isNotEmpty() }
                .take(1)
                .map { false },
            downloads.state
                .filter { state -> state.hasPending() }
                .take(1)
                .map { false },
            turnedOn(preferences.libraryUpdateInterval()),
            turnedOn(preferences.backupInterval()),
        )

    /** Whether to show the system prompt now; a yes is remembered so it is not asked unprompted again. */
    fun claimPrompt(
        isGranted: Boolean,
        isForced: Boolean,
    ): Boolean {
        val shown = preferences.hasShownNotifPermission()
        val isAsked = !isGranted && (isForced || !shown.get())

        if (isAsked) shown.set(true)

        return isAsked
    }

    // The first value is the stored one, which the user did not just choose.
    private fun turnedOn(interval: Preference<Int>): Flow<Boolean> =
        interval
            .changes()
            .drop(1)
            .filter { hours -> hours > 0 }
            .map { true }
}
