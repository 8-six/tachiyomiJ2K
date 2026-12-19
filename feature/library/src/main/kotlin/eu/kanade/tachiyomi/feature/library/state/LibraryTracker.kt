package eu.kanade.tachiyomi.feature.library.state

/** A tracker the user is logged in to, offered by the library's tracker filter. */
data class LibraryTracker(
    val id: Long,
    val name: String,
)
