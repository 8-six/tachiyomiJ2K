@file:Suppress("MissingUseCall") // Archives and streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

internal class ZipFileArchive(
    private val zip: ZipFile,
    private val indexed: Map<String, ZipEntry>,
) : EpubArchive {
    override val names: Set<String> = indexed.keys

    override fun open(name: String): InputStream? = indexed[name]?.let(zip::getInputStream)

    override fun close() {
        zip.close()
    }
}
