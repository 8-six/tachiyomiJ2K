package eu.kanade.tachiyomi.core.download

import java.io.IOException

class FakeDownloadQueuePersistence(
    var payload: String? = null,
) : DownloadQueuePersistence {
    val savedPayloads = mutableListOf<String>()
    var loadFailure: IOException? = null
    var saveFailure: IOException? = null

    override fun load(): String? {
        loadFailure?.let { error -> throw error }

        return payload
    }

    override fun save(payload: String) {
        saveFailure?.let { error -> throw error }

        this.payload = payload
        savedPayloads.add(payload)
    }
}
