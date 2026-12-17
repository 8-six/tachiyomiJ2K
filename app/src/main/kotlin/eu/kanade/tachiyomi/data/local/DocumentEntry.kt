package eu.kanade.tachiyomi.data.local

import android.provider.DocumentsContract

/** One row of a document provider's listing. [lastModified] and [size] are 0 when the provider leaves them out. */
internal data class DocumentEntry(
    val documentId: String,
    val name: String,
    val mimeType: String,
    val lastModified: Long,
    val size: Long,
) {
    val isDirectory: Boolean
        get() = mimeType == DocumentsContract.Document.MIME_TYPE_DIR
}
