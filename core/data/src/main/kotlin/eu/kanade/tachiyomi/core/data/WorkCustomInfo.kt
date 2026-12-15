package eu.kanade.tachiyomi.core.data

/**
 * Overrides edited by the user over the source metadata. Null fields fall back to [WorkMetadata];
 * null [genres] falls back to the original genres while an empty list hides them. [hasCover] is
 * tracked separately because snapshots used by migration load only the cover presence, not bytes.
 */
data class WorkCustomInfo(
    val title: String? = null,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String>? = null,
    val status: Int? = null,
    val cover: WorkCustomCover? = null,
    val hasCover: Boolean = cover != null,
) {
    val hasMetadataOverrides: Boolean
        get() =
            title != null ||
                author != null ||
                artist != null ||
                description != null ||
                genres != null ||
                status != null
}
