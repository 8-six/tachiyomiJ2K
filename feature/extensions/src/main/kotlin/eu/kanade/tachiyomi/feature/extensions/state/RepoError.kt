package eu.kanade.tachiyomi.feature.extensions.state

/** Why a URL was not saved; the dialog shows it under the field. */
enum class RepoError {
    BLANK,
    INVALID,
    DUPLICATE,
    UNREACHABLE,
}
