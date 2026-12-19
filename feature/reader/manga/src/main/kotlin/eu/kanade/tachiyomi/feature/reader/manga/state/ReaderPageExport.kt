package eu.kanade.tachiyomi.feature.reader.manga.state

/** Writes reader pages out of the app: to the pictures folder, or to the one file the share sheet reads. */
interface ReaderPageExport {
    /** Saves [page] where J2K saves pages, the pictures folder of the app. False when it cannot be written. */
    suspend fun save(page: ExportedPage): Boolean

    /**
     * Replaces the last shared page with [page] and returns a content URI for it, or null when it
     * cannot be written.
     */
    suspend fun share(page: ExportedPage): String?
}
