@file:Suppress("MissingUseCall") // Archives and streams are returned to the caller, which closes them.

package eu.kanade.tachiyomi.source.local

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.parser.Parser
import java.io.Closeable
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

private const val CONTAINER = "META-INF/container.xml"
private const val ENCRYPTION = "META-INF/encryption.xml"
private const val RIGHTS = "META-INF/rights.xml"
private const val MIN_TEXT_PER_SECTION = 150
private const val SAMPLED_SECTIONS = 12

private val FONT_OBFUSCATION = setOf("http://www.idpf.org/2008/embedding", "http://ns.adobe.com/pdf/enc#RC")

/**
 * An EPUB read as a book. Opening reads the container and the package document only. Every read is bounded in size,
 * entries are never written to disk, and a link cannot leave the archive.
 */
class EpubBook private constructor(
    private val zip: ZipFile,
    private val entries: Map<String, ZipEntry>,
    packagePath: String,
    private val packageDocument: Document,
) : Closeable {
    data class Section(
        val path: String,
        /** Title from the table of contents, or null when the section is not listed. */
        val title: String?,
    )

    data class Metadata(
        val title: String?,
        val authors: List<String>,
        val description: String?,
        val language: String?,
        val publisher: String?,
        val date: String?,
        /** Path of the declared cover image in the archive. */
        val coverPath: String?,
        /** Fixed-layout books are pages of images, read as comics. */
        val isFixedLayout: Boolean,
    )

    private val lowerCaseNames: Map<String, String> by lazy { entries.keys.associateBy { it.lowercase() } }

    private val manifest: Map<String, ManifestItem> = parseManifest(packageDocument, packagePath)

    val metadata: Metadata by lazy { readEpubMetadata(packageDocument, manifest) { entryName(it) != null } }

    /** Sections in reading order (linear spine items), each with its title from the table of contents. */
    val sections: List<Section> by lazy {
        val titles = EpubNavigation(packageDocument, manifest) { readXml(it) }.titles()
        val pages = spine().filter { it.isHtml && entryName(it.path) != null }

        pages.map { Section(path = it.path, title = titles[it.path]) }
    }

    /**
     * True when the book is protected by DRM. Font obfuscation also uses encryption.xml but is not DRM: anything else
     * that is encrypted, or an Adobe rights.xml, is.
     */
    val isProtected: Boolean by lazy {
        val encryption = readXml(ENCRYPTION)
        val methods =
            encryption?.let {
                it.getElementsByTag("EncryptionMethod") + it.getElementsByTag("enc:EncryptionMethod")
            }

        entryName(RIGHTS) != null || methods.orEmpty().any { it.attr("Algorithm") !in FONT_OBFUSCATION }
    }

    /**
     * Whether the book is read as text: its sections hold text. A fixed-layout book, or one whose sections are only
     * images, is a comic. Looks at up to [sample] sections.
     */
    fun isBook(sample: Int = SAMPLED_SECTIONS): Boolean {
        val checked = sections.take(sample)
        val textLength = checked.sumOf { section -> readDocument(section.path)?.run { body().text().length } ?: 0 }

        return !metadata.isFixedLayout && checked.isNotEmpty() && textLength / checked.size >= MIN_TEXT_PER_SECTION
    }

    /**
     * Image paths in reading order: every img and SVG image of every XHTML page of the spine. Pages marked non-linear
     * (often the cover) are included, as in the J2K comic reader.
     */
    fun imagePaths(): List<String> {
        val pages = spine(includeNonLinear = true).filter { it.mediaType == XHTML }
        val paths = pages.flatMap { page -> imagesOf(page.path) }

        return paths.filter { entryName(it) != null }
    }

    /** The bytes of the file at [path], or null when it is missing, unreadable or larger than [limit]. */
    fun readBytes(
        path: String,
        limit: Int = LocalLimits.TEXT_BYTES,
    ): ByteArray? {
        val stream = open(path, limit.toLong()) ?: return null

        return stream.use { orNullOnBadFile { it.readAtMost(limit) } }
    }

    /** A stream of the file at [path], failing with an IOException after [limit] bytes. */
    fun open(
        path: String,
        limit: Long = LocalLimits.IMAGE_BYTES,
    ): InputStream? {
        val entry = entryName(path)?.let { entries[it] } ?: return null

        return orNullOnBadFile { BoundedInputStream(zip.getInputStream(entry), limit) }
    }

    override fun close() {
        zip.close()
    }

    private fun spine(includeNonLinear: Boolean = false): List<ManifestItem> {
        val references =
            packageDocument.select("spine > itemref").filter { includeNonLinear || it.attr("linear") != "no" }

        return references.mapNotNull { manifest[it.attr("idref")] }
    }

    private fun imagesOf(pagePath: String): List<String> {
        val document = readDocument(pagePath) ?: return emptyList()

        return imageSources(document).map { resolveArchivePath(base = pagePath, href = it) }
    }

    private fun entryName(path: String): String? {
        val candidates = listOf(path, percentDecode(path))

        return candidates.firstOrNull { it in entries }
            ?: candidates.firstNotNullOfOrNull { lowerCaseNames[it.lowercase()] }
    }

    private fun readDocument(path: String): Document? =
        readBytes(path)?.let { Jsoup.parse(String(it, charsetOf(it)), "") }

    private fun readXml(path: String): Document? = entryName(path)?.let { parseXml(zip, entries.getValue(it)) }

    companion object {
        /** The book in [file], or null when the file is not a readable EPUB. */
        fun open(file: File): EpubBook? {
            val zip = orNullOnBadFile { ZipFile(file) } ?: return null
            val book = orNullOnBadFile { build(zip) }

            if (book == null) {
                zip.close()
            }

            return book
        }

        private fun build(zip: ZipFile): EpubBook? {
            val entries = indexEntries(zip) ?: return null
            val packagePath = findPackagePath(zip, entries)
            val document = packagePath?.let { parseXml(zip, entries.getValue(it)) }

            return if (packagePath != null && document != null) {
                EpubBook(zip = zip, entries = entries, packagePath = packagePath, packageDocument = document)
            } else {
                null
            }
        }

        // Windows tools write backslashes in entry names. Names that could escape a directory are dropped.
        private fun indexEntries(zip: ZipFile): Map<String, ZipEntry>? {
            val all =
                zip
                    .entries()
                    .asSequence()
                    .take(LocalLimits.ARCHIVE_ENTRIES + 1)
                    .toList()

            return if (all.size > LocalLimits.ARCHIVE_ENTRIES) {
                null
            } else {
                val files =
                    all.filterNot { it.isDirectory }.associateBy { it.name.replace(oldChar = '\\', newChar = '/') }

                files.filterKeys { isSafeRelativePath(it) }
            }
        }

        private fun findPackagePath(
            zip: ZipFile,
            entries: Map<String, ZipEntry>,
        ): String? {
            val container = entries[CONTAINER]?.let { parseXml(zip, it) }
            val declared = container?.selectFirst("rootfile[full-path]")?.attr("full-path")
            val path = declared?.let { listOf(it, percentDecode(it)).firstOrNull { candidate -> candidate in entries } }

            return path ?: entries.keys.sorted().firstOrNull { it.endsWith(".opf", ignoreCase = true) }
        }

        private fun parseXml(
            zip: ZipFile,
            entry: ZipEntry,
        ): Document? {
            val bytes = orNullOnBadFile { zip.getInputStream(entry).use { it.readAtMost(LocalLimits.PACKAGE_BYTES) } }

            return bytes?.let { Jsoup.parse(String(it, charsetOf(it)), "", Parser.xmlParser()) }
        }
    }
}
