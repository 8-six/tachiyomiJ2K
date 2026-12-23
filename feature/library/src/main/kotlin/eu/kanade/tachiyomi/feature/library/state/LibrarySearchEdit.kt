package eu.kanade.tachiyomi.feature.library.state

/** The search text after an insert, where its cursor goes and, for a pending value, where the new part starts. */
data class LibrarySearchEdit(
    val text: String,
    val cursor: Int,
    val pendingStart: Int?,
)
