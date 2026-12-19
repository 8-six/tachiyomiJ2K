package eu.kanade.tachiyomi.data.backup

import android.content.ContentResolver
import android.net.Uri
import eu.kanade.tachiyomi.core.download.DownloadPath
import eu.kanade.tachiyomi.data.download.SafTree
import java.io.IOException
import java.io.OutputStream

private const val BACKUP_MIME = "application/octet-stream"

/** The `automatic/` folder in a SAF tree the user picked; it is created on first use. */
internal class SafBackupFolder(
    private val resolver: ContentResolver,
    tree: Uri,
) : BackupFolder {
    private val saf = SafTree(resolver, tree)
    private val folderId by lazy { saf.directoryId(DownloadPath(listOf(AUTOMATIC_FOLDER))) }

    override fun names(): List<String> = saf.children(folderId).filterNot { it.isDirectory }.map { it.name }

    override fun delete(name: String) {
        val node = saf.children(folderId).firstOrNull { child -> child.name == name }

        if (node != null) saf.delete(node.id)
    }

    override fun create(name: String): OutputStream {
        val id = saf.create(parentId = folderId, mime = BACKUP_MIME, name = name)

        // The caller writes and closes it.
        @Suppress("MissingUseCall")
        val output = resolver.openOutputStream(saf.uriOf(id), "wt")

        return output ?: throw IOException("Cannot open $name")
    }
}
