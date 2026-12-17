package eu.kanade.tachiyomi.feature.tracking.state

import androidx.compose.runtime.Immutable

/** One tracker row of the tracking settings. */
@Immutable
data class TrackerAccount(
    val syncId: Int,
    val name: String,
    val loginKind: TrackerLoginKind,
    val isLogged: Boolean,
    val username: String = "",
    /** Set while a login finishes, which shows a progress indicator in place of the logged-in mark. */
    val isBusy: Boolean = false,
    /** Kitsu logs in with an email address, the others with a user name. */
    val isEmailLogin: Boolean = false,
)
