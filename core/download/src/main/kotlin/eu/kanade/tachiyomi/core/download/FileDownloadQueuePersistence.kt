package eu.kanade.tachiyomi.core.download

import java.io.File

class FileDownloadQueuePersistence(
    file: File,
) : DownloadQueuePersistence {
    private val indexPersistence = FileDownloadIndexPersistence(file)

    override fun load(): String? = indexPersistence.load()

    override fun save(payload: String) {
        indexPersistence.save(payload)
    }
}
