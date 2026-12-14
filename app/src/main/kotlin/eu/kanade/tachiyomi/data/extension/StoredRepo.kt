package eu.kanade.tachiyomi.data.extension

import kotlinx.serialization.Serializable

/** One repository the user keeps. The field names are the stored format. */
@Serializable
data class StoredRepo(
    val url: String,
    val isEnabled: Boolean = true,
)
