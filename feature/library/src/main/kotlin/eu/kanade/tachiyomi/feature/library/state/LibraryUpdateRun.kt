package eu.kanade.tachiyomi.feature.library.state

import eu.kanade.tachiyomi.domain.library.update.LibraryUpdateRequest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** The library update that runs now, so a section header can turn its refresh button while its own runs. */
interface LibraryUpdateRun {
    /** The running request, or null when no update runs. */
    val request: StateFlow<LibraryUpdateRequest?>

    companion object {
        /** Reports no update at all, for screens built without the app's update job. */
        val None: LibraryUpdateRun =
            object : LibraryUpdateRun {
                override val request: StateFlow<LibraryUpdateRequest?> = MutableStateFlow(null)
            }
    }
}
