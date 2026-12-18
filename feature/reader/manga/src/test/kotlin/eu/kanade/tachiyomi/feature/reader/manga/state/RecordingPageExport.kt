package eu.kanade.tachiyomi.feature.reader.manga.state

/** Records the pages the reader exports; [isSaved] and [sharedUri] set what the export answers. */
internal class RecordingPageExport(
    private val isSaved: Boolean = true,
    private val sharedUri: String? = "content://pages/shared.jpg",
) : ReaderPageExport {
    val saved = mutableListOf<ExportedPage>()
    val shared = mutableListOf<ExportedPage>()

    override suspend fun save(page: ExportedPage): Boolean {
        saved += page

        return isSaved
    }

    override suspend fun share(page: ExportedPage): String? {
        shared += page

        return sharedUri
    }
}
