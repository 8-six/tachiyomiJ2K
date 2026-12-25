package eu.kanade.tachiyomi.data.download

import android.content.AttributionSource
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import android.provider.DocumentsContract.Document
import java.io.File
import java.io.FileNotFoundException

class FakeDocumentsProvider(
    context: Context,
    private val root: File,
    private val authority: String,
    private val treeId: String = "root",
) : ContentProvider() {
    private data class Node(
        val id: String,
        val name: String,
        val mime: String,
        val parentId: String?,
    )

    init {
        ContentProvider::class.java
            .getDeclaredField("mContext")
            .apply { isAccessible = true }
            .set(this, context)
        ContentProvider::class.java
            .getDeclaredField("mAuthority")
            .apply { isAccessible = true }
            .set(this, authority)
        ContentProvider::class.java
            .getDeclaredField("mAuthorities")
            .apply { isAccessible = true }
            .set(this, arrayOf(authority))
        ensureCallingSource()
    }

    private val nodes =
        mutableMapOf(
            treeId to Node(id = treeId, name = "", mime = Document.MIME_TYPE_DIR, parentId = null),
        )
    private var nextId = 1

    /** The card with the folder was taken out: the system answers without a cursor. */
    var isRemoved = false

    /** The user took the grant back: the system refuses every request. */
    var isRevoked = false

    /** Another app deleted the documents: the system's provider throws this, not a missing file. */
    var isForgetful = false

    /** What a folder opens as, on a provider that lets folders be opened as the system's does. */
    var openFolder: File? = null

    fun treeUri(): Uri =
        Uri
            .Builder()
            .scheme("content")
            .authority(authority)
            .appendPath("tree")
            .appendPath(treeId)
            .build()

    override fun onCreate(): Boolean = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? {
        ensureCallingSource()

        if (isRemoved) return null

        checkGrant()

        val parentId = DocumentsContract.getDocumentId(uri)
        val columns = projection ?: DEFAULT_PROJECTION
        val cursor = MatrixCursor(columns)

        for (node in nodes.values.filter { it.parentId == parentId }.sortedBy { it.name }) {
            val row =
                columns.map { column ->
                    when (column) {
                        Document.COLUMN_DOCUMENT_ID -> {
                            node.id
                        }

                        Document.COLUMN_DISPLAY_NAME -> {
                            node.name
                        }

                        Document.COLUMN_MIME_TYPE -> {
                            node.mime
                        }

                        Document.COLUMN_SIZE -> {
                            if (node.mime ==
                                Document.MIME_TYPE_DIR
                            ) {
                                0L
                            } else {
                                fileOf(node.id).length()
                            }
                        }

                        else -> {
                            null
                        }
                    }
                }

            cursor.addRow(row)
        }

        return cursor
    }

    @Suppress("DEPRECATION") // Robolectric runs newer SDKs; Bundle.getParcelable(String) is enough here.
    override fun call(
        method: String,
        arg: String?,
        extras: Bundle?,
    ): Bundle? {
        ensureCallingSource()
        checkGrant()

        val parameters = extras ?: Bundle.EMPTY
        val target = parameters.getParcelable<Uri>("uri") ?: error("Missing target uri")

        return when (method) {
            "android:createDocument" -> createDocument(target, parameters)
            "android:deleteDocument" -> deleteDocument(target)
            "android:renameDocument" -> renameDocument(target, parameters)
            else -> super.call(method, arg, extras)
        }
    }

    override fun openFile(
        uri: Uri,
        mode: String,
    ): ParcelFileDescriptor {
        ensureCallingSource()
        checkGrant()

        val id = DocumentsContract.getDocumentId(uri)

        require(!isForgetful) { "Missing file for $id" }

        val node = nodes[id] ?: throw FileNotFoundException("Missing document $id")

        if (node.mime == Document.MIME_TYPE_DIR) {
            val folder = openFolder ?: throw FileNotFoundException("Cannot open directory $id")

            return ParcelFileDescriptor.open(folder, ParcelFileDescriptor.MODE_READ_ONLY)
        }

        val file = fileOf(id)

        file.parentFile?.mkdirs()

        val flags =
            if (mode.contains('r') && !mode.contains('w')) {
                ParcelFileDescriptor.MODE_READ_ONLY
            } else {
                ParcelFileDescriptor.MODE_CREATE or ParcelFileDescriptor.MODE_READ_WRITE or
                    ParcelFileDescriptor.MODE_TRUNCATE
            }

        return ParcelFileDescriptor.open(file, flags)
    }

    override fun getType(uri: Uri): String? = nodes[DocumentsContract.getDocumentId(uri)]?.mime

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    private fun checkGrant() {
        if (isRevoked) throw SecurityException("Permission Denial: $authority")
    }

    private fun ensureCallingSource() {
        val field =
            ContentProvider::class.java.getDeclaredField("mCallingAttributionSource").apply { isAccessible = true }

        if (field.get(this) == null) field.set(this, ThreadLocal<AttributionSource>())
    }

    private fun createDocument(
        parentUri: Uri,
        parameters: Bundle,
    ): Bundle {
        val parentId = DocumentsContract.getDocumentId(parentUri)
        val name = checkNotNull(parameters.getString("_display_name"))
        val mime = checkNotNull(parameters.getString("mime_type"))
        val id = "doc-${nextId++}"

        nodes[id] = Node(id = id, name = name, mime = mime, parentId = parentId)

        return Bundle().apply {
            putParcelable("uri", documentUri(id))
        }
    }

    private fun deleteDocument(targetUri: Uri): Bundle {
        val id = DocumentsContract.getDocumentId(targetUri)
        val removed = nodes.values.filter { node -> node.id == id || node.parentId == id }.map { node -> node.id }

        removed.forEach(nodes::remove)
        removed.forEach { removedId ->
            nodes.values.filter { node -> node.parentId == removedId }.forEach { child -> nodes.remove(child.id) }
            fileOf(removedId).deleteRecursively()
        }

        return Bundle().apply {
            putBoolean("success", true)
        }
    }

    private fun renameDocument(
        targetUri: Uri,
        parameters: Bundle,
    ): Bundle {
        val id = DocumentsContract.getDocumentId(targetUri)
        val node = checkNotNull(nodes[id])
        val name = checkNotNull(parameters.getString("_display_name"))

        nodes[id] = node.copy(name = name)

        return Bundle().apply {
            putParcelable("uri", documentUri(id))
        }
    }

    private fun documentUri(id: String): Uri = DocumentsContract.buildDocumentUriUsingTree(treeUri(), id)

    private fun fileOf(id: String): File = File(root, id)

    private companion object {
        val DEFAULT_PROJECTION =
            arrayOf(
                Document.COLUMN_DOCUMENT_ID,
                Document.COLUMN_DISPLAY_NAME,
                Document.COLUMN_MIME_TYPE,
                Document.COLUMN_SIZE,
            )
    }
}
