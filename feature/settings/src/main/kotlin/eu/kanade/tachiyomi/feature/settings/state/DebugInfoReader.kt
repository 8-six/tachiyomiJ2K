package eu.kanade.tachiyomi.feature.settings.state

fun interface DebugInfoReader {
    suspend fun read(): DebugInfo
}
