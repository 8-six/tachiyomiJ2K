package eu.kanade.tachiyomi.core.novel.epub

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser
import java.io.ByteArrayOutputStream
import java.io.Closeable
import java.io.File
import java.nio.charset.Charset
import java.util.zip.ZipEntry
import java.util.zip.ZipFile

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
        val isFixedLayout: Boolean,
    )

    private data class Item(
        val id: String,
        val path: String,
        val mediaType: String,
        val properties: String,
    )

    private val zip = ZipFile(file)
    private val entries: Map<String, ZipEntry> = zip.entries().asSequence().associateBy { it.name }

    private val packagePath: String =
        readXml("META-INF/container.xml")
            ?.run { selectFirst("rootfile[full-path]") }
            ?.run { attr("full-path").takeIf { entry(it) != null } }
            ?: entries.keys.firstOrNull { it.endsWith(".opf", ignoreCase = true) }
            ?: throw IllegalArgumentException("Not an EPUB: no package document")

    private val packageDocument: Document =
        checkNotNull(readXml(packagePath)) { "Missing package document $packagePath" }

    // Parsed stylesheets by archive path, so a book's CSS is parsed once for every section
    private val cssCache = mutableMapOf<String, NovelCss>()

    /**
     * The book's unique identifier (the one the package's `unique-identifier` attribute names), or "" when it declares
     * none.
     */
    val uniqueIdentifier: String by lazy {
        val identifiers = packageDocument.getElementsByTag("dc:identifier")
        val wantedId = packageDocument.selectFirst("package")?.attr("unique-identifier").orEmpty()
        val match = identifiers.firstOrNull { wantedId.isNotEmpty() && it.attr("id") == wantedId }

        (match ?: identifiers.firstOrNull())?.run { text().trim() }.orEmpty()
    }

    // Font obfuscation algorithm by archive path, from META-INF/encryption.xml
    private val fontAlgorithms: Map<String, String> by lazy {
        readXml(ENCRYPTION_PATH)?.let(::fontAlgorithmsOf).orEmpty()
    }

    private val manifest: Map<String, Item> =
        packageDocument
            .select("manifest > item")
            .filter { it.attr("href").isNotEmpty() }
            .associate { item ->
                item.attr("id") to
                    Item(
                        id = item.attr("id"),
                        path = resolve(base = packagePath, href = item.attr("href")),
                        mediaType = item.attr("media-type"),
                        properties = item.attr("properties"),
                    )
            }

    val metadata: Metadata by lazy {
        val meta = packageDocument.selectFirst("metadata")

        fun dublinCore(name: String) =
            meta
                ?.getElementsByTag("dc:$name")
                .orEmpty()
                .mapNotNull { it.text().trim().takeIf(String::isNotEmpty) }

        val cover =
            manifest.values.firstOrNull { "cover-image" in it.properties.split(' ') }?.path
                ?: meta?.run { manifest[select("meta[name=cover]").attr("content")]?.path }

        Metadata(
            title = dublinCore("title").firstOrNull(),
            authors = dublinCore("creator").distinct(),
            description = dublinCore("description").firstOrNull()?.let { Jsoup.parse(it).text() },
            language = dublinCore("language").firstOrNull(),
            publisher = dublinCore("publisher").firstOrNull(),
            coverPath = cover?.takeIf { entry(it) != null },
            isFixedLayout = meta?.run { select("meta[property=rendition:layout]").text().trim() } == "pre-paginated",
        )
    }

    /** Sections in reading order (linear spine items), each with its title from the table of contents. */
    val sections: List<Section> by lazy {
        val titles = tableOfContents()

        packageDocument
            .select("spine > itemref")
            .asSequence()
            .filter { it.attr("linear") != "no" }
            .mapNotNull { manifest[it.attr("idref")] }
            .filter { it.mediaType in HTML_MEDIA_TYPES || it.path.endsWith("html", true) }
            .filter { entry(it.path) != null }
            .map { Section(path = it.path, title = titles[it.path]) }
            .toList()
    }

    /**
     * True when the book is protected by DRM. Font obfuscation (IDPF and Adobe) also uses `encryption.xml` but is not
     * DRM; anything else encrypted, or an Adobe `rights.xml`, is.
     */
    val isProtected: Boolean by lazy {
        entry("META-INF/rights.xml") != null || readXml(ENCRYPTION_PATH)?.let(::hasDrmEncryption) == true
    }

    /**
     * Whether the book is read as text: its sections hold text. A fixed-layout book, or one whose sections are only
     * images, is a comic and stays in the manga reader. Looks at up to [sample] sections.
     */
    fun isBook(sample: Int = 12): Boolean {
        if (metadata.isFixedLayout) return false
        val checked = sections.take(sample)

        return checked.isNotEmpty() &&
            checked.sumOf { section ->
                runCatching { readDocument(section.path).body().text().length }.getOrDefault(0)
            } / checked.size >= MIN_TEXT_PER_SECTION
    }

    /** The font obfuscation algorithm declared for the file at [path], or null when the file is stored plain. */

    fun fontAlgorithm(path: String): String? = fontAlgorithms[resolve(base = "", href = path)] ?: fontAlgorithms[path]

    /**
     * The body HTML of the section at [path]. Images are pointed at [imageUri] of their path in the archive; an image
     * it returns null for is dropped. The stylesheets the section links or embeds are applied, and the embedded fonts
     * they declare are pointed at [fontUri] of their path in the archive. When the body carries a writing mode, the
     * result is wrapped in a `div` with that mode, as the body HTML alone would lose it.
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
            val uri = imageUri(resolve(base = path, href = image.attr("src")))

            if (uri == null) image.remove() else image.attr("src", uri)
        }

        // SVG covers: <svg><image xlink:href="…"/></svg>
        document.select("svg").forEach { svg ->
            val href = svg.selectFirst("image")?.let { it.attr("xlink:href").ifEmpty { it.attr("href") } }
            val uri = href?.takeIf { it.isNotEmpty() }?.let { imageUri(resolve(base = path, href = it)) }

            if (uri == null) svg.remove() else svg.replaceWith(Element("img").attr("src", uri))
        }

        val body = document.body()
        val root = body.parent()
        val writingMode =
            listOf("vertical-rl", "vertical-lr").firstOrNull { mode ->
                "writing-mode:$mode" in body.attr(STYLE)
            }

        val wrapper = Element("div")

        writingMode?.let { wrapper.attr(STYLE, "writing-mode:$it") }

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

        for (element in document.allElements) {
            val (sheet, sheetPath) = stylesheetOf(element, path, ::cssForPath) ?: continue

            css = css.plus(sheet)
            sheet.fontFaces.forEach { face ->
                addFont(
                    fonts = fonts,
                    face = face,
                    resolvedPath = resolve(base = sheetPath, href = face.src),
                    fontUri = fontUri,
                )
            }
        }

        return css to fonts
    }

    // A linked stylesheet is parsed once per NovelEpub instance
    private fun cssForPath(path: String): NovelCss? {
        val cached = cssCache[path]

        if (cached != null) return cached
        val sheet = readBytes(path)?.let { bytes -> NovelCss.parse(String(bytes, charsetOf(bytes))) }

        if (sheet != null) cssCache[path] = sheet
        return sheet
    }

    /** The bytes of the file at [path] in the archive, or null. */
    fun readBytes(path: String): ByteArray? =
        entry(path)?.let { entry -> zip.getInputStream(entry).use { it.readBytes() } }

    override fun close() {
        zip.close()
    }

    private fun tableOfContents(): Map<String, String> {
        val nav = manifest.values.firstOrNull { "nav" in it.properties.split(' ') }

        return titlesOf(nav?.path, ::readXml, ::navigationTitles).ifEmpty {
            val ncx =
                packageDocument.selectFirst("spine[toc]")?.run { manifest[attr("toc")] }
                    ?: manifest.values.firstOrNull { it.mediaType == "application/x-dtbncx+xml" }

            titlesOf(ncx?.path, ::readXml, ::ncxTitles)
        }
    }

    private fun readDocument(path: String): Document {
        val bytes = readBytes(path) ?: throw IllegalArgumentException("Missing section $path")
        val text = String(bytes, charsetOf(bytes))

        return Jsoup.parse(text, "")
    }

    private fun readXml(path: String): Document? =
        readBytes(path)?.let { bytes -> Jsoup.parse(String(bytes, charsetOf(bytes)), "", Parser.xmlParser()) }

    // Books name files inconsistently: an href may be percent-encoded or differ in case from the archive entry.
    private fun entry(path: String): ZipEntry? =
        entries[path]
            ?: entries[percentDecode(path)]
            ?: entries.entries
                .firstOrNull { it.key.equals(path, true) || it.key.equals(percentDecode(path), true) }
                ?.value

    companion object {
        private const val MIN_TEXT_PER_SECTION = 150
        private const val CHARSET_SNIFF_LENGTH = 1024
        private const val HEX_RADIX = 16
        private const val PERCENT_ESCAPE_LENGTH = 3

        private val UTF_16BE_BOM = byteArrayOf(0xFE.toByte(), 0xFF.toByte())
        private val UTF_16LE_BOM = byteArrayOf(0xFF.toByte(), 0xFE.toByte())

        private val XML_ENCODING = Regex("""<\?xml[^>]*encoding\s*=\s*["']([A-Za-z0-9._-]+)["']""")

        private val META_CHARSET = Regex("""<meta[^>]*charset\s*=\s*["']?([A-Za-z0-9._-]+)""", RegexOption.IGNORE_CASE)

        /** The charset declared in the first bytes (BOM, XML declaration or `meta`), UTF-8 by default. */
        fun charsetOf(bytes: ByteArray): Charset =
            when {
                bytes.startsWith(UTF_16BE_BOM) -> Charsets.UTF_16BE
                bytes.startsWith(UTF_16LE_BOM) -> Charsets.UTF_16LE
                else -> declaredCharset(bytes) ?: Charsets.UTF_8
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
            val out = ByteArrayOutputStream()
            var i = 0

            while (i < text.length) {
                val c = text[i]

                if (c == '%' && i + PERCENT_ESCAPE_LENGTH <= text.length) {
                    val value =
                        text
                            .substring(startIndex = i + 1, endIndex = i + PERCENT_ESCAPE_LENGTH)
                            .toIntOrNull(HEX_RADIX)

                    if (value != null) {
                        out.write(value)
                        i += PERCENT_ESCAPE_LENGTH
                        continue
                    }
                }

                out.write(c.toString().toByteArray(Charsets.UTF_8))
                i++
            }

            return out.toString(Charsets.UTF_8.name())
        }

        private fun declaredCharset(bytes: ByteArray): Charset? {
            val head =
                String(
                    bytes = bytes,
                    offset = 0,
                    length = minOf(a = bytes.size, b = CHARSET_SNIFF_LENGTH),
                    charset = Charsets.ISO_8859_1,
                )
            val name = (XML_ENCODING.find(head) ?: META_CHARSET.find(head))?.let { match -> match.groupValues[1] }

            return name?.let { runCatching { Charset.forName(it) }.getOrNull() }
        }

        private fun ByteArray.startsWith(prefix: ByteArray): Boolean =
            size >= prefix.size && prefix.indices.all { this[it] == prefix[it] }
    }
}

private const val ENCRYPTION_PATH = "META-INF/encryption.xml"
private const val STYLE = "style"

private val FONT_OBFUSCATION = setOf("http://www.idpf.org/2008/embedding", "http://ns.adobe.com/pdf/enc#RC")
private val WHITESPACE = Regex("""\s+""")
private val HTML_MEDIA_TYPES = setOf("application/xhtml+xml", "text/html")

// Encryption documents may or may not use the `enc` namespace prefix.
private fun Element.encryptionElements(name: String): List<Element> =
    getElementsByTag("enc:$name").ifEmpty { getElementsByTag(name) }

private fun fontAlgorithmsOf(encryption: Document): Map<String, String> =
    buildMap {
        encryption.encryptionElements("EncryptedData").forEach { data ->
            val algorithm =
                data.encryptionElements("EncryptionMethod").firstOrNull()?.run {
                    attr("Algorithm").takeIf { it.isNotEmpty() }
                }

            val uri =
                data.encryptionElements("CipherReference").firstOrNull()?.run { attr("URI").takeIf { it.isNotEmpty() } }

            if (algorithm != null && uri != null) put(key = NovelEpub.resolve(base = "", href = uri), value = algorithm)
        }
    }

// Font obfuscation also lives in encryption.xml but is not DRM.
private fun hasDrmEncryption(encryption: Document): Boolean =
    encryption.encryptionElements("EncryptionMethod").any { it.attr("Algorithm") !in FONT_OBFUSCATION }

private fun isRemote(href: String): Boolean = href.contains("://") || href.startsWith("//") || href.startsWith("data:")

private fun linkedStylesheetPath(
    link: Element,
    base: String,
): String? {
    val isStylesheet = link.attr("rel").split(WHITESPACE).any { it.equals("stylesheet", true) }
    val href = link.attr("href").trim()

    return if (isStylesheet && href.isNotEmpty() && !isRemote(href)) NovelEpub.resolve(base, href) else null
}

// A style element resolves its fonts against the section, a linked stylesheet against its own path.
private fun stylesheetOf(
    element: Element,
    path: String,
    cssForPath: (String) -> NovelCss?,
): Pair<NovelCss, String>? =
    when (element.tagName().lowercase()) {
        "link" -> linkedStylesheetPath(element, path)?.let { sheetPath -> cssForPath(sheetPath)?.to(sheetPath) }
        STYLE -> NovelCss.parse(element.data().ifEmpty { element.html() }) to path
        else -> null
    }

private fun addFont(
    fonts: MutableMap<String, String>,
    face: NovelCss.FontFace,
    resolvedPath: String,
    fontUri: (String) -> String?,
) {
    if (isRemote(face.src)) return
    val uri = fontUri(resolvedPath) ?: return

    fonts[face.family.trim().lowercase()] = uri
}

private fun MutableMap<String, String>.addTitle(
    base: String,
    href: String,
    title: String,
) {
    val clean = title.replace(WHITESPACE, " ").trim()

    if (href.isNotEmpty() && clean.isNotEmpty()) putIfAbsent(NovelEpub.resolve(base, href.substringBefore('#')), clean)
}

private fun titlesOf(
    path: String?,
    readXml: (String) -> Document?,
    parse: (document: Document, base: String) -> Map<String, String>,
): Map<String, String> {
    val document = path?.let(readXml)

    return if (path != null && document != null) parse(document, path) else emptyMap()
}

private fun navigationTitles(
    document: Document,
    base: String,
): Map<String, String> {
    val titles = mutableMapOf<String, String>()
    val toc =
        document.select("nav").firstOrNull { it.attr("epub:type") == "toc" || it.attr("role") == "doc-toc" }
            ?: document.selectFirst("nav")

    toc?.run { select("a[href]").forEach { titles.addTitle(base = base, href = it.attr("href"), title = it.text()) } }

    return titles
}

private fun ncxTitles(
    document: Document,
    base: String,
): Map<String, String> {
    val titles = mutableMapOf<String, String>()

    document.select("navPoint").forEach { point ->
        val label = point.selectFirst("navLabel > text")?.text().orEmpty()
        val src =
            point
                .children()
                .firstOrNull { it.tagName().equals("content", true) }
                ?.attr("src")
                .orEmpty()

        titles.addTitle(base = base, href = src, title = label)
    }

    return titles
}
