package eu.kanade.tachiyomi.extension

sealed interface LoadFailure {
    data object MissingVersionName : LoadFailure

    data class UnsupportedLibVersion(
        val libVersion: Double?,
    ) : LoadFailure

    data object NotSigned : LoadFailure

    data object NsfwNotAllowed : LoadFailure

    data object MissingSourceClass : LoadFailure

    data class SourceClassFailed(
        val className: String,
        val cause: Throwable,
    ) : LoadFailure

    data class UnknownSourceType(
        val className: String,
        val type: String,
    ) : LoadFailure
}
