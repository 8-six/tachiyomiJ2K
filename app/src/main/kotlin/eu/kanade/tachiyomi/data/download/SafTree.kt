package eu.kanade.tachiyomi.data.download

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import eu.kanade.tachiyomi.core.download.DownloadPath
import java.io.IOException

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
            DocumentsContract.createDocument(resolver, uriOf(parentId), mime, name)
                ?: throw IOException("Cannot create $name")
        val id = DocumentsContract.getDocumentId(created)
        val actualName = children(parentId).firstOrNull { it.id == id }?.name.orEmpty()

        // A provider may rename on conflict ("name (1)") or add an extension; the layout depends on exact names.
        if (actualName != name) {
            DocumentsContract.deleteDocument(resolver, created)

            throw IOException("The provider stored $name as '$actualName'")
        }

        return id
    }

    fun children(parentId: String): List<SafNode> {
        val uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, parentId)
        val cursor = resolver.query(uri, PROJECTION, null, null, null)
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
        DocumentsContract.moveDocument(resolver, uriOf(node.id), uriOf(sourceParentId), uriOf(targetParentId))
            ?: throw IOException("Cannot move ${node.name}")

    fun rename(
        uri: Uri,
        name: String,
    ) {
        DocumentsContract.renameDocument(resolver, uri, name) ?: throw IOException("Cannot rename to $name")
    }

    fun delete(id: String): Boolean = DocumentsContract.deleteDocument(resolver, uriOf(id))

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
