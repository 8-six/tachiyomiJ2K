package eu.kanade.tachiyomi.extension.update

interface ExtensionUpdateSource {
    /** Reads the installed extensions, fetches the repositories and returns both. */
    suspend fun load(): ExtensionUpdateInput
}
