package eu.kanade.tachiyomi.core.track.comick

import kotlinx.serialization.Serializable

/** One title, looked up by its HID. */
@Serializable
internal data class ComickTitleLookupResult(
    val data: ComickSearchItem,
)
