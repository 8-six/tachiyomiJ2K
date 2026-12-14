package eu.kanade.tachiyomi.extension

/**
 * The extensions of every repository that answered, in repository order. [failures] names each repository that did
 * not, so the caller can tell "no extensions" from "no connection".
 */
data class RepoFetchResult(
    val extensions: List<AvailableExtension>,
    val failures: List<RepoFailure>,
)
