package eu.kanade.tachiyomi.core.ui.cover

/** The app's answer to what a source sends, as this module knows no sources. */
fun interface SourceCoverRequests {
    /** Null for a source that is not installed or has no web side; its covers are then asked for plainly. */
    suspend fun requestFor(cover: SourceCover): SourceCoverRequest?
}
