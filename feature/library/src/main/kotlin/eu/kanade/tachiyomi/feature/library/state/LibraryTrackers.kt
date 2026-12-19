package eu.kanade.tachiyomi.feature.library.state

/** The trackers the user is logged in to, in the user's order, for J2K's tracker filter. */
fun interface LibraryTrackers {
    fun loggedIn(): List<LibraryTracker>
}
