package eu.kanade.tachiyomi.feature.extensions.state

import kotlinx.coroutines.flow.Flow

/** The extension and LNReader plugin repositories the user keeps; the app backs it with its stores. */
interface ReposCatalog {
    /** Both kinds with their names and last checks, again on every change. */
    val repos: Flow<List<RepoInfo>>

    /**
     * Reads [url] as an index of [kind] and returns the URL to keep, which is the real index when [url] points to
     * one. Throws when it can't be read or is not such an index.
     */
    suspend fun validate(
        kind: RepoKind,
        url: String,
    ): String

    /** Adds [url], in place of [replaced] when an edit names one. */
    suspend fun save(
        kind: RepoKind,
        url: String,
        replaced: String?,
    )

    suspend fun remove(
        kind: RepoKind,
        url: String,
    )

    /** Switches an extension repository on or off; a switched off one is kept but not read. */
    suspend fun setEnabled(
        url: String,
        isEnabled: Boolean,
    )
}
