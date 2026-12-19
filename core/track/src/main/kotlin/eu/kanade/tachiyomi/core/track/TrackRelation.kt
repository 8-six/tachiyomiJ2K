package eu.kanade.tachiyomi.core.track

/**
 * A series a tracker lists as related to another one. [kind] is the tracker's relation type in lower case with
 * underscores, such as `sequel` or `side_story`; [mediaId] is 0 when the tracker gives none.
 */
data class TrackRelation(
    val syncId: Int,
    val kind: String,
    val title: String,
    val mediaId: Long = 0,
    val coverUrl: String = "",
    val trackingUrl: String = "",
)
