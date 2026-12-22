package eu.kanade.tachiyomi.feature.reader.novel.state

/** Takes an illustration of the book out of the reader, as J2K's viewer saves and shares it. */
interface NovelImageExport {
    /** Saves the image of [source] with the pictures; false when it cannot be read or written. */
    suspend fun save(
        source: String,
        workTitle: String,
    ): Boolean

    /** A content URI of the image of [source] for the share sheet, or null when it cannot be read. */
    suspend fun share(
        source: String,
        workTitle: String,
    ): String?
}
