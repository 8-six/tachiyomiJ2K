package eu.kanade.tachiyomi.core.download

interface DownloadQueuePersistence {
    fun load(): String?

    fun save(payload: String)
}
