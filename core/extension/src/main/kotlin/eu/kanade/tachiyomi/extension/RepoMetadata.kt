package eu.kanade.tachiyomi.extension

import kotlinx.serialization.Serializable

/** Display data of a repository. Persisted in preferences, so the field names are part of the stored format. */
@Serializable
data class RepoMetadata(
    val name: String,
    val website: String,
    val discordUrl: String? = null,
)
