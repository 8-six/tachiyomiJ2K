package eu.kanade.tachiyomi.feature.manga.state

/** Reads the picture behind a content address the picker returned; the app reads it off the main thread. */
fun interface CoverFileReader {
    suspend fun read(uri: String): CoverFile
}
