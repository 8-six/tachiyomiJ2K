package eu.kanade.tachiyomi.extension

/** The repository list the user keeps. The host decides where it is stored. */
interface ExtensionRepoStore {
    /** The index URLs to fetch, without the disabled ones. */
    fun enabledRepos(): List<String>

    /** Replaces [oldUrl] by [newUrl] in the list, keeping its enabled state. A missing [oldUrl] changes nothing. */
    fun replaceRepo(
        oldUrl: String,
        newUrl: String,
    )

    fun saveMetadata(
        indexUrl: String,
        metadata: RepoMetadata,
    )
}
