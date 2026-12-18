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
    private val archive: EpubArchive,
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

    private val lowerCaseNames: Map<String, String> by lazy { archive.names.associateBy { it.lowercase() } }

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
     * images, is a comic. A short book with text and no images is still a book: as a comic it would have no pages.
     * Looks at up to [sample] sections.
     */
    fun isBook(sample: Int = SAMPLED_SECTIONS): Boolean {
        val checked = sections.take(sample)
        val documents = checked.mapNotNull { section -> readDocument(section.path) }
        val textLength = documents.sumOf { document -> document.body().text().length }
        val hasImages = documents.any { document -> imageSources(document).isNotEmpty() }
        val isTextOnly = textLength > 0 && !hasImages

        return !metadata.isFixedLayout &&
            checked.isNotEmpty() &&
            (textLength / checked.size >= MIN_TEXT_PER_SECTION || isTextOnly)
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
        val name = entryName(path) ?: return null

        return orNullOnBadFile { archive.open(name)?.let { input -> BoundedInputStream(input, limit) } }
    }

    override fun close() {
        archive.close()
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

        return candidates.firstOrNull { it in archive.names }
            ?: candidates.firstNotNullOfOrNull { lowerCaseNames[it.lowercase()] }
    }

    private fun readDocument(path: String): Document? =
        readBytes(path)?.let { Jsoup.parse(String(it, charsetOf(it)), "") }

    private fun readXml(path: String): Document? =
        entryName(path)?.let { name -> parseXml(archive = archive, name = name) }

    companion object {
        /** The book in [file], or null when the file is not a readable EPUB. */
        fun open(file: File): EpubBook? {
            val zip = orNullOnBadFile { ZipFile(file) } ?: return null
            val entries = orNullOnBadFile { indexEntries(zip) }
            val book =
                entries?.let { indexed ->
                    orNullOnBadFile { build(archive = ZipFileArchive(zip = zip, indexed = indexed)) }
                }

            if (book == null) {
                zip.close()
            }

            return book
        }

        /** The book in [bytes], or null when the bytes are not a readable EPUB. */
        fun open(bytes: ByteArray): EpubBook? {
            val archive = orNullOnBadFile { BytesArchive.open(bytes) } ?: return null
            val book = orNullOnBadFile { build(archive = archive) }

            if (book == null) {
                archive.close()
            }

            return book
        }

        private fun build(archive: EpubArchive): EpubBook? {
            val packagePath = findPackagePath(archive) ?: return null

            return parseXml(archive = archive, name = packagePath)?.let { document ->
                EpubBook(
                    archive = archive,
                    packagePath = packagePath,
                    packageDocument = document,
                )
            }
        }

        // Windows tools write backslashes in entry names. Names that could escape a directory are dropped.
        private fun indexEntries(zip: ZipFile): Map<String, ZipEntry>? = indexEntries(zip.entries().asSequence())

        private fun indexEntries(entries: Sequence<ZipEntry>): Map<String, ZipEntry>? {
            val all = entries.take(LocalLimits.ARCHIVE_ENTRIES + 1).toList()

            return if (all.size > LocalLimits.ARCHIVE_ENTRIES) {
                null
            } else {
                val files =
                    all.filterNot { it.isDirectory }.associateBy { it.name.replace(oldChar = '\\', newChar = '/') }

                files.filterKeys { isSafeRelativePath(it) }
            }
        }

        private fun findPackagePath(archive: EpubArchive): String? {
            val container = if (CONTAINER in archive.names) parseXml(archive = archive, name = CONTAINER) else null
            val declared = container?.selectFirst("rootfile[full-path]")?.attr("full-path")
            val path =
                declared?.let { value ->
                    listOf(value, percentDecode(value)).firstOrNull { candidate -> candidate in archive.names }
                }

            return path ?: archive.names.sorted().firstOrNull { it.endsWith(".opf", ignoreCase = true) }
        }

        private fun parseXml(
            archive: EpubArchive,
            name: String,
        ): Document? {
            val bytes =
                orNullOnBadFile {
                    archive.open(name)?.use { input ->
                        BoundedInputStream(input, LocalLimits.PACKAGE_BYTES.toLong())
                            .readAtMost(LocalLimits.PACKAGE_BYTES)
                    }
                }

            return bytes?.let { Jsoup.parse(String(it, charsetOf(it)), "", Parser.xmlParser()) }
        }
    }
}
