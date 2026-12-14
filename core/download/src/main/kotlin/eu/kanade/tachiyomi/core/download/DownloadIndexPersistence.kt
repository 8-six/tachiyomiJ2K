package eu.kanade.tachiyomi.core.download

interface DownloadIndexPersistence {
    fun load(): String?

    fun save(payload: String)
}
