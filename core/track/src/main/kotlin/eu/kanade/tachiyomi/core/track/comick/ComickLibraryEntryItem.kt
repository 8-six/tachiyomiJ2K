package eu.kanade.tachiyomi.core.track.comick

import kotlinx.serialization.Serializable

/** A title in the user's library. [status] is the follow status of the API, see [fromApiListStatus]. */
@Serializable
internal data class ComickLibraryEntryItem(
    val hid: String,
    val title: String,
    val status: Int,
    val progress: ComickLibraryEntryProgress? = null,
    val rating: Double? = null,
)
