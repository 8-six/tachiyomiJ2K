package eu.kanade.tachiyomi.data.reader

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.net.URLDecoder
import java.security.MessageDigest

/**
 * Copies the images a chapter's HTML takes from its own container (a download folder or archive, or an EPUB) into
 * [root], so the reader loads them as files while offline. Each chapter gets one folder; the oldest folders beyond
 * [MAX_CHAPTERS] are removed.
 */
internal class NovelLocalImages(
    private val root: File,
) {
    /**
     * The image sources of [html], as written there, mapped to the file URI of their copy. [documentPath] is the
     * HTML's own path inside its container, so `../Images/a.jpg` of `OEBPS/Text/s1.xhtml` reads `OEBPS/Images/a.jpg`.
     * An image downloaded with the chapter is named by [LOCAL_IMAGE_ATTRIBUTE]. [read] returns the bytes of a
     * container path, or null when the container has no such file.
     */
    @Synchronized
    fun resolve(
        html: String,
        chapterId: String,
        documentPath: String,
        read: (String) -> ByteArray?,
    ): Map<String, String> {
        val wanted = if ('<' in html) wantedImages(html = html, documentPath = documentPath) else emptyMap()

        if (wanted.isEmpty()) return emptyMap()

        val folder = File(root, digest(chapterId))
        val copies = mutableMapOf<String, File>()
        val resolved = mutableMapOf<String, String>()

        folder.mkdirs()

        for (path in wanted.values.toSet()) {
            copy(folder = folder, path = path, read = read)?.let { file -> copies[path] = file }
        }

        for ((source, path) in wanted) {
            copies[path]?.let { file -> resolved[source] = FILE_SCHEME + file.absolutePath }
        }

        folder.setLastModified(System.currentTimeMillis())
        trim()

        return resolved
    }

    private fun wantedImages(
        html: String,
        documentPath: String,
    ): Map<String, String> {
        val directory = documentPath.substringBeforeLast('/', missingDelimiterValue = "")
        val wanted = linkedMapOf<String, String>()

        for (image in Jsoup.parse(html).select("img").take(MAX_IMAGES)) {
            val source = sourceOf(image)
            val downloaded = image.attr(LOCAL_IMAGE_ATTRIBUTE).trim().takeIf { name -> name.isNotEmpty() }
            val path =
                when {
                    source == null -> null
                    downloaded != null -> containerPath(directory = "", relative = downloaded)
                    isRelative(source) -> containerPath(directory = directory, relative = source)
                    else -> null
                }

            if (source != null && path != null) wanted[source] = path
        }

        return wanted
    }

    @Suppress("SwallowedException") // A file that cannot be copied stays out and the image is not shown.
    private fun copy(
        folder: File,
        path: String,
        read: (String) -> ByteArray?,
    ): File? {
        val bytes = read(path)?.takeIf { data -> data.isNotEmpty() && data.size <= MAX_IMAGE_BYTES } ?: return null
        val extension =
            path
                .substringAfterLast('/')
                .substringAfterLast('.', missingDelimiterValue = "")
                .lowercase()
                .filter(Char::isLetterOrDigit)
                .take(MAX_EXTENSION_LENGTH)
        val file = File(folder, if (extension.isEmpty()) digest(path) else "${digest(path)}.$extension")

        return try {
            file.writeBytes(bytes)
            file
        } catch (error: IOException) {
            null
        }
    }

    private fun trim() {
        val folders = root.listFiles { file -> file.isDirectory }.orEmpty().sortedByDescending(File::lastModified)

        folders.drop(MAX_CHAPTERS).forEach(File::deleteRecursively)
    }

    internal companion object {
        /** The attribute the downloader writes on an image it saved next to the chapter, naming that file. */
        const val LOCAL_IMAGE_ATTRIBUTE = "data-novel-local"
        private const val FILE_SCHEME = "file://"
        private const val MAX_CHAPTERS = 8
        private const val MAX_IMAGES = 500
        const val MAX_IMAGE_BYTES = 32 * 1024 * 1024
        private const val MAX_EXTENSION_LENGTH = 5
        private const val DIGEST_BYTES = 12

        // The parser reads the same attributes in this order, so the key matches the source it registers.
        private val IMAGE_ATTRIBUTES = listOf("data-src", "data-lazy-src", "data-original", "src")
        private val SCHEME = Regex("^[a-zA-Z][a-zA-Z0-9+.-]*:")

        private fun isRelative(source: String): Boolean =
            !source.startsWith("//") && !source.startsWith("#") && !SCHEME.containsMatchIn(source)

        /** The source of an img element, as written there. */
        internal fun sourceOf(image: Element): String? =
            IMAGE_ATTRIBUTES
                .map { attribute -> image.attr(attribute).trim() }
                .firstOrNull { value -> value.isNotEmpty() }

        /**
         * The page of an EPUB, in the encoding it declares. Books often draw their cover with an SVG around one image,
         * which the chapter parser does not read: the image takes its place.
         */
        internal fun epubPage(bytes: ByteArray): Document {
            val document = Jsoup.parse(ByteArrayInputStream(bytes), null, "")

            for (drawing in document.select("svg:has(image)")) {
                for (image in drawing.select("image")) {
                    val source = image.attr("xlink:href").ifBlank { image.attr("href") }

                    if (source.isNotBlank()) drawing.before(Element("img").attr("src", source))
                }

                drawing.remove()
            }

            return document
        }

        /**
         * Rewrites the relative image sources of [document], whose path in its container is [documentPath], to paths
         * from the container root, so pages from several folders joined into one HTML resolve with an empty document
         * path. The directory is escaped, as [containerPath] decodes the source once.
         */
        internal fun rootImageSources(
            document: Document,
            documentPath: String,
        ) {
            val directory =
                documentPath
                    .substringBeforeLast('/', missingDelimiterValue = "")
                    .replace(oldValue = "%", newValue = "%25")
                    .replace(oldValue = "#", newValue = "%23")
                    .replace(oldValue = "?", newValue = "%3F")
            val prefix = if (directory.isEmpty()) "/" else "/$directory/"

            for (image in document.select("img")) {
                val attribute = IMAGE_ATTRIBUTES.firstOrNull { name -> image.attr(name).isNotBlank() } ?: continue
                val source = image.attr(attribute).trim()
                val isFromDocument = isRelative(source) && !source.startsWith("/")

                if (isFromDocument) image.attr(attribute, prefix + source)
            }
        }

        /** [relative] joined to [directory] inside the container, or null when it climbs above the container root. */
        @Suppress("SwallowedException") // A malformed escape is not a file the container can have.
        internal fun containerPath(
            directory: String,
            relative: String,
        ): String? {
            val bare = relative.substringBefore('#').substringBefore('?')
            val decoded =
                try {
                    URLDecoder.decode(bare.replace(oldValue = "+", newValue = "%2B"), "UTF-8")
                } catch (error: IllegalArgumentException) {
                    return null
                }

            val start = if (decoded.startsWith("/")) emptyList() else directory.split('/').filter(String::isNotEmpty)
            val segments = start.toMutableList()
            var isOutside = false

            for (segment in decoded.split('/')) {
                when (segment) {
                    "", "." -> Unit
                    ".." -> if (segments.isEmpty()) isOutside = true else segments.removeAt(segments.lastIndex)
                    else -> segments += segment
                }
            }

            return segments.joinToString("/").takeIf { path -> !isOutside && path.isNotEmpty() }
        }

        private fun digest(value: String): String =
            MessageDigest
                .getInstance("SHA-256")
                .digest(value.toByteArray())
                .take(DIGEST_BYTES)
                .joinToString("") { byte -> "%02x".format(byte) }
    }
}
