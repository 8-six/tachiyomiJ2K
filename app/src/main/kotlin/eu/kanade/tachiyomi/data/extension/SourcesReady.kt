package eu.kanade.tachiyomi.data.extension

/**
 * Suspends while the installed extensions load for the first time. Work that Android starts with the app would
 * otherwise take a source that is still loading for a missing one.
 */
fun interface SourcesReady {
    suspend fun await()
}
