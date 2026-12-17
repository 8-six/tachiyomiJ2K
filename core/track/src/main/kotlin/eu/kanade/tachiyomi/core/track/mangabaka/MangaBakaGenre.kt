package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.Serializable

/** A genre of MangaBaka: the slug series list it by, like `slice_of_life`, and its label. */
@Serializable
internal data class MangaBakaGenre(
    val label: String,
    val value: String,
)
