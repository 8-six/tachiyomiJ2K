package eu.kanade.tachiyomi.extension

data class RepoFailure(
    val indexUrl: String,
    val cause: Throwable,
)
