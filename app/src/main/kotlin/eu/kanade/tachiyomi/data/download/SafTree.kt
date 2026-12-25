package eu.kanade.tachiyomi.data.download

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import android.util.Log
import eu.kanade.tachiyomi.core.download.DownloadPath
import java.io.IOException

/**
 * What [ask] gets from the folder's provider. A grant that is gone, a missing file or an operation it does not know
 * comes back as a runtime exception of the provider's choice, and all of them mean that the storage failed.
 */
@Suppress("TooGenericExceptionCaught")
internal inline fun <T> fromProvider(ask: () -> T): T =
    try {
        ask()
    } catch (error: RuntimeException) {
        throw IOException("The download folder refused: ${error.message.orEmpty()}", error)
    }

/** Name-based navigation in a SAF document tree: one child query per path segment. */
internal class SafTree(
    private val resolver: ContentResolver,
    private val tree: Uri,
) {
    private val rootId = DocumentsContract.getTreeDocumentId(tree)

    fun find(path: DownloadPath): SafNode? {
        var node = SafNode(id = rootId, name = "", isDirectory = true, size = 0L)

        for (segment in path.segments) {
            node = children(node.id).firstOrNull { it.name == segment } ?: return null
        }

        return node
    }

    fun directoryId(path: DownloadPath): String {
        var id = rootId

        for (segment in path.segments) {
            val existing = children(id).firstOrNull { it.name == segment }

            if (existing != null && !existing.isDirectory) throw IOException("Not a directory: $segment")

            id = existing?.id ?: create(parentId = id, mime = Document.MIME_TYPE_DIR, name = segment)
        }

        return id
    }

    fun create(
        parentId: String,
        mime: String,
        name: String,
    ): String {
        val created =
            fromProvider { DocumentsContract.createDocument(resolver, uriOf(parentId), mime, name) }
                ?: throw IOException("Cannot create $name")
        val id = DocumentsContract.getDocumentId(created)
        val actualName = children(parentId).firstOrNull { it.id == id }?.name.orEmpty()

        // A provider may rename on conflict ("name (1)") or add an extension; the layout depends on exact names.
        if (actualName != name) {
            fromProvider { DocumentsContract.deleteDocument(resolver, created) }

            throw IOException("The provider stored $name as '$actualName'")
        }

        return id
    }

    /** Whether the provider still answers for the tree; it does not once its card is out or its grant is gone. */
    fun isReachable(): Boolean = query(rootId)?.use { true } == true

    // A folder that cannot be asked, its card out or its grant gone, answers as one without documents.
    @Suppress("MissingUseCall") // Both callers close it.
    private fun query(parentId: String): Cursor? =
        try {
            fromProvider {
                resolver.query(
                    DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId),
                    PROJECTION,
                    null,
                    null,
                    null,
                )
            }
        } catch (error: IOException) {
            Log.w("TachiDownload", "Cannot read the download folder", error)

            null
        }

    fun children(parentId: String): List<SafNode> {
        val cursor = query(parentId)
        val nodes =
            cursor?.use { rows ->
                buildList {
                    while (rows.moveToNext()) add(node(rows))
                }
            }

        return nodes.orEmpty()
    }

    private fun node(cursor: Cursor) =
        SafNode(
            id = cursor.getString(ID),
            name = cursor.getString(NAME),
            isDirectory = cursor.getString(MIME) == Document.MIME_TYPE_DIR,
            size = if (cursor.isNull(SIZE)) 0L else cursor.getLong(SIZE),
        )

    fun moveTo(
        node: SafNode,
        sourceParentId: String,
        targetParentId: String,
    ): Uri =
        fromProvider {
            DocumentsContract.moveDocument(resolver, uriOf(node.id), uriOf(sourceParentId), uriOf(targetParentId))
        } ?: throw IOException("Cannot move ${node.name}")

    fun rename(
        uri: Uri,
        name: String,
    ) {
        fromProvider { DocumentsContract.renameDocument(resolver, uri, name) }
            ?: throw IOException("Cannot rename to $name")
    }

    fun delete(id: String): Boolean = fromProvider { DocumentsContract.deleteDocument(resolver, uriOf(id)) }

    fun uriOf(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(tree, id)

    private companion object {
        const val ID = 0
        const val NAME = 1
        const val MIME = 2
        const val SIZE = 3
        val PROJECTION =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_SIZE,
            )
    }
}
