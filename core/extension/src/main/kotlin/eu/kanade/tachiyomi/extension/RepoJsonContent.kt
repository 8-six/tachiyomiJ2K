package eu.kanade.tachiyomi.extension

/** What a `repo.json` says. [indexUrl] is null when the file only carries metadata. */
data class RepoJsonContent(
    val indexUrl: String?,
    val metadata: RepoMetadata?,
)
