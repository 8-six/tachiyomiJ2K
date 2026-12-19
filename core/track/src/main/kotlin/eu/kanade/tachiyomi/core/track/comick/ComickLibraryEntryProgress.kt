package eu.kanade.tachiyomi.core.track.comick

import kotlinx.serialization.Serializable

/** The progress of a library entry. The chapter number is a string in ComicK's API. */
@Serializable
internal data class ComickLibraryEntryProgress(
    val number: String? = null,
)
