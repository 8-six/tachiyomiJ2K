package eu.kanade.tachiyomi.novel.epub

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.Closeable
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

// 8SIX -->

/**
 * An EPUB read as a book. Opening reads only the container, the package document and the table of contents; each
 * section of the spine is read when asked for, so a book of 500 files opens as fast as a short one.
 *
 * Handles EPUB 2 (`toc.ncx`) and EPUB 3 (`nav.xhtml`), section charsets from the XML declaration or a `meta` tag,
 * percent-encoded and non-ASCII file names, and refuses DRM-protected books ([isProtected]).
 */
class NovelEpub(
    file: File,
) : Closeable {
    data class Section(
        /** Path of the section in the archive. */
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
        /** Path of the declared cover image in the archive. */
        val coverPath: String?,
        /** Fixed-layout books are pages of images, read as comics. */
        val fixedLayout: Boolean,
    )

    private class Item(
        val id: String,
        val path: String,
        val mediaType: String,
        val properties: String,
    )

    private val zip = ZipFile(file)
    private val entries: Map<String, ZipEntry> = zip.entries().asSequence().associateBy { it.name }

    /** Path of the package document. */
    private val packagePath: String =
        entry("META-INF/container.xml")
            ?.let { readXml(it) }
            ?.selectFirst("rootfile[full-path]")
            ?.attr("full-path")
            ?.takeIf { entry(it) != null }
            ?: entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
            ?: throw IllegalArgumentException("Not an EPUB: no package document")

    private val packageDocument: Document = readXml(entry(packagePath)!!)

    // Parsed stylesheets by archive path, so a book's CSS is parsed once for every section
    private val cssCache = mutableMapOf<String, NovelCss>()

    /** The book's unique identifier (the one the package's `unique-identifier` attribute names), or "" when it declares none. */
    val uniqueIdentifier: String by lazy {

        val identifiers = packageDocument.getElementsByTag("dc:identifier")
        val wantedId = packageDocument.selectFirst("package")?.attr("unique-identifier").orEmpty()
        val match = identifiers.firstOrNull { wantedId.isNotEmpty() && it.attr("id") == wantedId }
        (match ?: identifiers.firstOrNull())?.text()?.trim().orEmpty()
    }

    // Font obfuscation algorithm by archive path, from META-INF/encryption.xml
    private val fontAlgorithms: Map<String, String> by lazy {
        val encryption = entry("META-INF/encryption.xml")?.let { readXml(it) } ?: return@lazy emptyMap()
        val encrypted =
            encryption.getElementsByTag("enc:EncryptedData").ifEmpty { encryption.getElementsByTag("EncryptedData") }
        val algorithms = mutableMapOf<String, String>()
        encrypted.forEach { data ->
            val method =
                data
                    .getElementsByTag("enc:EncryptionMethod")
                    .ifEmpty { data.getElementsByTag("EncryptionMethod") }
                    .firstOrNull() ?: return@forEach
            val algorithm = method.attr("Algorithm").takeIf { it.isNotEmpty() } ?: return@forEach
            val reference =
                data
                    .getElementsByTag("enc:CipherReference")
                    .ifEmpty { data.getElementsByTag("CipherReference") }
                    .firstOrNull() ?: return@forEach
            val uri = reference.attr("URI").takeIf { it.isNotEmpty() } ?: return@forEach
            algorithms[resolve("", uri)] = algorithm
        }
        algorithms
    }

    private val manifest: Map<String, Item> =
        packageDocument
            .select("manifest > item")
            .mapNotNull { item ->
                val href = item.attr("href").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                Item(item.attr("id"), resolve(packagePath, href), item.attr("media-type"), item.attr("properties"))
            }.associateBy { it.id }

    val metadata: Metadata by lazy {
        val meta = packageDocument.selectFirst("metadata")

        fun dc(name: String) =
            meta
                ?.getElementsByTag("dc:$name")
                .orEmpty()
                .map { it.text().trim() }
                .filter(String::isNotEmpty)
        val cover =
            manifest.values.firstOrNull { "cover-image" in it.properties.split(' ') }?.path
                ?: meta
                    ?.select("meta[name=cover]")
                    ?.attr("content")
                    ?.let { manifest[it]?.path }
        Metadata(
            title = dc("title").firstOrNull(),
            authors = dc("creator").distinct(),
            description = dc("description").firstOrNull()?.let { Jsoup.parse(it).text() },
            language = dc("language").firstOrNull(),
            publisher = dc("publisher").firstOrNull(),
            coverPath = cover?.takeIf { entry(it) != null },
            fixedLayout = meta?.select("meta[property=rendition:layout]")?.text()?.trim() == "pre-paginated",
        )
    }

    /** Sections in reading order (linear spine items), each with its title from the table of contents. */
    val sections: List<Section> by lazy {
        val titles = tableOfContents()
        packageDocument
            .select("spine > itemref")
            .filter { it.attr("linear") != "no" }
            .mapNotNull { manifest[it.attr("idref")] }
            .filter { it.mediaType == "application/xhtml+xml" || it.mediaType == "text/html" || it.path.endsWith("html", true) }
            .filter { entry(it.path) != null }
            .map { Section(it.path, titles[it.path]) }
    }

    /**
     * True when the book is protected by DRM. Font obfuscation (IDPF and Adobe) also uses `encryption.xml` but is not
     * DRM; anything else encrypted, or an Adobe `rights.xml`, is.
     */
    val isProtected: Boolean by lazy {
        if (entry("META-INF/rights.xml") != null) return@lazy true
        val encryption = entry("META-INF/encryption.xml")?.let { readXml(it) } ?: return@lazy false
        encryption.getElementsByTag("enc:EncryptionMethod").ifEmpty { encryption.getElementsByTag("EncryptionMethod") }.any {
            it.attr("Algorithm") !in FONT_OBFUSCATION
        }
    }

    /**
     * Whether the book is read as text: its sections hold text. A fixed-layout book, or one whose sections are only
     * images, is a comic and stays in the manga reader. Looks at up to [sample] sections.
     */
    fun isBook(sample: Int = 12): Boolean {
        if (metadata.fixedLayout) return false
        val checked = sections.take(sample)
        if (checked.isEmpty()) return false
        val text = checked.sumOf { section -> runCatching { readDocument(section.path).body().text().length }.getOrDefault(0) }
        return text / checked.size >= MIN_TEXT_PER_SECTION
    }

    /** The font obfuscation algorithm declared for the file at [path], or null when the file is stored plain. */

    fun fontAlgorithm(path: String): String? = fontAlgorithms[resolve("", path)] ?: fontAlgorithms[path]

    /**
     * The body HTML of the section at [path]. Images are pointed at [imageUri] of their path in the archive; an image it
     * returns null for is dropped. The stylesheets the section links or embeds are applied, and the embedded fonts they
     * declare are pointed at [fontUri] of their path in the archive. When the body carries a writing mode, the result is
     * wrapped in a `div` with that mode, as the body HTML alone would lose it.
     */
    fun readSection(
        path: String,
        imageUri: (String) -> String?,
        fontUri: (String) -> String? = { null },
    ): String {
        val document = readDocument(path)
        // Apply the section's CSS before removing the style and link elements that carry it
        val (css, fonts) = collectCss(document, path, fontUri)
        css.apply(document, fonts)
        document.select("script, style, link").remove()
        document.select("img[src]").forEach { image ->
            val uri = imageUri(resolve(path, image.attr("src")))
            if (uri == null) image.remove() else image.attr("src", uri)
        }
        // SVG covers: <svg><image xlink:href="…"/></svg>
        document.select("svg").forEach { svg ->
            val href = svg.selectFirst("image")?.let { it.attr("xlink:href").ifEmpty { it.attr("href") } }
            val uri = href?.takeIf { it.isNotEmpty() }?.let { imageUri(resolve(path, it)) }
            if (uri == null) svg.remove() else svg.replaceWith(Element("img").attr("src", uri))
        }
        val body = document.body()
        val root = body.parent()
        val writingMode = listOf("vertical-rl", "vertical-lr").firstOrNull { mode -> "writing-mode:$mode" in body.attr("style") }
        val wrapper = Element("div")
        writingMode?.let { wrapper.attr("style", "writing-mode:$it") }
        for (attribute in listOf("dir", "lang", "xml:lang")) {
            body
                .attr(attribute)
                .ifEmpty { root?.attr(attribute).orEmpty() }
                .takeIf { it.isNotEmpty() }
                ?.let { wrapper.attr(attribute, it) }
        }
        return if (wrapper.attributes().size() == 0) body.html() else wrapper.html(body.html()).outerHtml()
    }

    // The CSS of a section in document order, and the embedded fonts it declares as lowercase family to URI
    private fun collectCss(
        document: Document,
        path: String,
        fontUri: (String) -> String?,
    ): Pair<NovelCss, Map<String, String>> {
        var css = NovelCss.parse("")
        val fonts = mutableMapOf<String, String>()
        document.allElements.forEach { element ->
            val tag = element.tagName().lowercase()
            if (tag == "link" && element.attr("rel").split(Regex("\\s+")).any { it.equals("stylesheet", true) }) {
                val href = element.attr("href").trim()
                if (href.isEmpty() || href.contains("://") || href.startsWith("//") || href.startsWith("data:")) return@forEach
                val stylesheetPath = resolve(path, href)
                val sheet = cssForPath(stylesheetPath) ?: return@forEach
                css = css.plus(sheet)
                sheet.fontFaces.forEach { face -> addFont(fonts, face, resolve(stylesheetPath, face.src), fontUri) }
            } else if (tag == "style") {
                val sheet = NovelCss.parse(element.data().ifEmpty { element.html() })
                css = css.plus(sheet)
                sheet.fontFaces.forEach { face -> addFont(fonts, face, resolve(path, face.src), fontUri) }
            }
        }
        return css to fonts
    }

    private fun addFont(
        fonts: MutableMap<String, String>,
        face: NovelCss.FontFace,
        resolvedPath: String,
        fontUri: (String) -> String?,
    ) {
        if (face.src.contains("://") || face.src.startsWith("//") || face.src.startsWith("data:")) return
        val uri = fontUri(resolvedPath) ?: return
        fonts[face.family.trim().lowercase()] = uri
    }

    // A linked stylesheet is parsed once per NovelEpub instance
    private fun cssForPath(path: String): NovelCss? {
        cssCache[path]?.let { return it }
        val bytes = readBytes(path) ?: return null
        val sheet = NovelCss.parse(String(bytes, charsetOf(bytes)))
        cssCache[path] = sheet
        return sheet
    }

    /** The bytes of the file at [path] in the archive, or null. */
    fun readBytes(path: String): ByteArray? = entry(path)?.let { entry -> zip.getInputStream(entry).use { it.readBytes() } }

    override fun close() = zip.close()

    private fun tableOfContents(): Map<String, String> {
        val titles = mutableMapOf<String, String>()

        fun add(
            base: String,
            href: String,
            title: String,
        ) {
            val clean = title.replace(Regex("\\s+"), " ").trim()
            if (href.isEmpty() || clean.isEmpty()) return
            titles.putIfAbsent(resolve(base, href.substringBefore('#')), clean)
        }
        // EPUB 3 navigation document
        manifest.values.firstOrNull { "nav" in it.properties.split(' ') }?.let { nav ->
            val document = entry(nav.path)?.let { readXml(it) } ?: return@let
            val toc =
                document.select("nav").firstOrNull { it.attr("epub:type") == "toc" || it.attr("role") == "doc-toc" }
                    ?: document.selectFirst("nav")
            toc?.select("a[href]")?.forEach { add(nav.path, it.attr("href"), it.text()) }
        }
        if (titles.isNotEmpty()) return titles
        // EPUB 2 NCX
        val ncx =
            packageDocument.selectFirst("spine[toc]")?.attr("toc")?.let { manifest[it] }
                ?: manifest.values.firstOrNull { it.mediaType == "application/x-dtbncx+xml" }
        ncx?.let { entry(it.path) }?.let { readXml(it) }?.select("navPoint")?.forEach { point ->
            val label = point.selectFirst("navLabel > text")?.text().orEmpty()
            val src =
                point
                    .children()
                    .firstOrNull { it.tagName().equals("content", true) }
                    ?.attr("src")
                    .orEmpty()
            add(ncx.path, src, label)
        }
        return titles
    }

    private fun readDocument(path: String): Document {
        val bytes = readBytes(path) ?: throw IllegalArgumentException("Missing section $path")
        val text = String(bytes, charsetOf(bytes))
        return Jsoup.parse(text, "")
    }

    private fun readXml(entry: ZipEntry): Document =
        zip.getInputStream(entry).use { stream ->
            val bytes = stream.readBytes()
            Jsoup.parse(String(bytes, charsetOf(bytes)), "", Parser.xmlParser())
        }

    /** Finds an entry by exact name, percent-decoded name, or case-insensitively. */
    private fun entry(path: String): ZipEntry? =
        entries[path]
            ?: entries[percentDecode(path)]
            ?: entries.entries.firstOrNull { it.key.equals(path, true) || it.key.equals(percentDecode(path), true) }?.value

    companion object {
        private const val MIN_TEXT_PER_SECTION = 150

        private val FONT_OBFUSCATION = setOf("http://www.idpf.org/2008/embedding", "http://ns.adobe.com/pdf/enc#RC")

        /** The charset declared in the first bytes (BOM, XML declaration or `meta`), UTF-8 by default. */
        fun charsetOf(bytes: ByteArray): Charset {
            if (bytes.size >= 2 && bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte()) return Charsets.UTF_16BE
            if (bytes.size >= 2 && bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte()) return Charsets.UTF_16LE
            val head = String(bytes, 0, minOf(bytes.size, 1024), Charsets.ISO_8859_1)
            val name =
                Regex("""<\?xml[^>]*encoding\s*=\s*["']([A-Za-z0-9._-]+)["']""").find(head)?.groupValues?.get(1)
                    ?: Regex("""<meta[^>]*charset\s*=\s*["']?([A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE).find(head)?.groupValues?.get(1)
            return name?.let { runCatching { Charset.forName(it) }.getOrNull() } ?: Charsets.UTF_8
        }

        /** [href] relative to the file at [base], as a normalized archive path. */
        fun resolve(
            base: String,
            href: String,
        ): String {
            val target = href.substringBefore('#')
            if (target.isEmpty()) return base
            val parts = if (target.startsWith("/")) mutableListOf() else base.split('/').dropLast(1).toMutableList()
            target.trimStart('/').split('/').forEach { part ->
                when (part) {
                    "", "." -> Unit
                    ".." -> if (parts.isNotEmpty()) parts.removeAt(parts.lastIndex)
                    else -> parts += part
                }
            }
            return percentDecode(parts.joinToString("/"))
        }

        /** Decodes %XX sequences as UTF-8 ("+" stays, unlike form decoding). */
        fun percentDecode(text: String): String {
            if ('%' !in text) return text
            val out = java.io.ByteArrayOutputStream()
            var i = 0
            while (i < text.length) {
                val c = text[i]
                if (c == '%' && i + 2 <= text.lastIndex) {
                    val value = text.substring(i + 1, i + 3).toIntOrNull(16)
                    if (value != null) {
                        out.write(value)
                        i += 3
                        continue
                    }
                }
                out.write(c.toString().toByteArray(Charsets.UTF_8))
                i++
            }
            return out.toString(Charsets.UTF_8.name())
        }
    }
}
// 8SIX <--
