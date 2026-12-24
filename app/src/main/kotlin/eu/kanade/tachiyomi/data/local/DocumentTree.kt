package eu.kanade.tachiyomi.data.local

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import java.io.File
import java.io.FileNotFoundException
import java.io.InputStream

/** A folder picked with the system file picker, read through its document provider. Blocking: call off main. */
internal class DocumentTree(
    private val resolver: ContentResolver,
    private val tree: Uri,
    private val cache: DocumentTreeCache,
) {
    fun uri(documentId: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, documentId)

    /** The children sorted by name, like a folder on disk. Empty when the provider refuses or the grant is gone. */
    fun children(parentId: String): List<DocumentEntry> {
        val listing = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)

        return try {
            resolver
                .query(listing, PROJECTION, null, null, null)
                ?.use(::entries)
                .orEmpty()
                .sortedBy { it.name }
        } catch (error: SecurityException) {
            Log.w(TAG, "No access to $tree", error)
            emptyList()
        } catch (error: IllegalArgumentException) {
            Log.w(TAG, "Cannot list $listing", error)
            emptyList()
        }
    }

    @Suppress("MissingUseCall") // The caller owns and closes the stream.
    fun open(documentId: String): InputStream? =
        try {
            resolver.openInputStream(uri(documentId))
        } catch (error: FileNotFoundException) {
            Log.w(TAG, "Cannot open $documentId", error)
            null
        } catch (error: SecurityException) {
            Log.w(TAG, "No access to $documentId", error)
            null
        } catch (error: IllegalArgumentException) {
            // What the system's provider throws for a document deleted by another app.
            Log.w(TAG, "Cannot open $documentId", error)
            null
        }

    @Suppress("MissingUseCall") // The cache closes the stream after copying it.
    fun copy(entry: DocumentEntry): File? = cache.copy(uri(entry.documentId), entry) { open(entry.documentId) }

    private fun entries(cursor: Cursor): List<DocumentEntry> =
        buildList {
            while (cursor.moveToNext()) {
                val id = cursor.getString(COLUMN_ID) ?: continue

                add(
                    DocumentEntry(
                        documentId = id,
                        name = cursor.getString(COLUMN_NAME).orEmpty(),
                        mimeType = cursor.getString(COLUMN_MIME).orEmpty(),
                        lastModified = cursor.longOrZero(COLUMN_MODIFIED),
                        size = cursor.longOrZero(COLUMN_SIZE),
                    ),
                )
            }
        }

    private fun Cursor.longOrZero(column: Int): Long = if (isNull(column)) 0L else getLong(column)

    private companion object {
        const val TAG = "DocumentTree"
        const val COLUMN_ID = 0
        const val COLUMN_NAME = 1
        const val COLUMN_MIME = 2
        const val COLUMN_MODIFIED = 3
        const val COLUMN_SIZE = 4

        val PROJECTION =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_LAST_MODIFIED,
                Document.COLUMN_SIZE,
            )
    }
}
