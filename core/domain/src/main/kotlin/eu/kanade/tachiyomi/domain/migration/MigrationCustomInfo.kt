package eu.kanade.tachiyomi.domain.migration

/** User overrides copied during migration; null fields mean no override over destination metadata. */
data class MigrationCustomInfo(
    val title: String? = null,
    val author: String? = null,
    val artist: String? = null,
    val description: String? = null,
    val genres: List<String>? = null,
    val status: Int? = null,
)
