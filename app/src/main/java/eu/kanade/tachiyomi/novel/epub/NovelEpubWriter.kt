package eu.kanade.tachiyomi.novel.epub

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Entities
import java.io.OutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

// 8SIX -->

/**
 * Writes an EPUB 3 book from novel chapters: `nav.xhtml` for EPUB 3 readers and `toc.ncx` for older ones, one XHTML file
 * per chapter, its images, and an optional cover. Images that are not in [Chapter.files] are dropped (a book must not
 * load from the network); their alt text stays.
 */
object NovelEpubWriter {
    data class Book(
        val title: String,
        val authors: List<String> = emptyList(),
        val description: String? = null,
        val language: String = "und",
        val identifier: String = "urn:uuid:${UUID.randomUUID()}",
        val cover: Resource? = null,
        val chapters: List<Chapter>,
        /** "Modified" date, ISO 8601 UTC without fractions, e.g. 2026-01-01T00:00:00Z. */
        val modified: String,
    )

    data class Chapter(
        val title: String,
        /** The chapter HTML: an HTML fragment or plain text. */
        val html: String,
        /** Local images by the name in their `data-novel-local` attribute. */
        val files: Map<String, Resource> = emptyMap(),
    )

    class Resource(
        val bytes: ByteArray,
        val mediaType: String,
    )

    private const val LOCAL_ATTRIBUTE = "data-novel-local"

    fun write(
        book: Book,
        output: OutputStream,
    ) {
        ZipOutputStream(output).use { zip ->
            // The mimetype entry comes first and is stored, so tools can detect the format
            val mimetype = "application/epub+zip".toByteArray()
            zip.putNextEntry(
                ZipEntry("mimetype").apply {
                    method = ZipEntry.STORED
                    size = mimetype.size.toLong()
                    compressedSize = mimetype.size.toLong()
                    crc = CRC32().apply { update(mimetype) }.value
                },
            )
            zip.write(mimetype)
            zip.closeEntry()
            zip.text("META-INF/container.xml", CONTAINER)

            val manifest = mutableListOf<Triple<String, String, String>>() // id, href, media type
            val spine = mutableListOf<String>()
            book.cover?.let { cover ->
                val href = "images/cover.${extension(cover.mediaType)}"
                zip.bytes("OEBPS/$href", cover.bytes)
                manifest += Triple("cover-image", href, cover.mediaType)
                zip.text(
                    "OEBPS/cover.xhtml",
                    page(book.title, """<div class="cover"><img src="$href" alt="${escape(book.title)}"/></div>"""),
                )
                manifest += Triple("cover", "cover.xhtml", "application/xhtml+xml")
                spine += "cover"
            }
            book.chapters.forEachIndexed { index, chapter ->
                val number = index + 1
                val body =
                    chapterBody(chapter, number) { name, resource ->
                        val href = "images/c${number}_$name"
                        zip.bytes("OEBPS/$href", resource.bytes)
                        manifest += Triple("c${number}_${name.replace(Regex("[^A-Za-z0-9_-]"), "_")}", href, resource.mediaType)
                        href
                    }
                zip.text("OEBPS/chapter$number.xhtml", page(chapter.title, "<h2>${escape(chapter.title)}</h2>\n$body"))
                manifest += Triple("chapter$number", "chapter$number.xhtml", "application/xhtml+xml")
                spine += "chapter$number"
            }
            zip.text("OEBPS/style.css", STYLE)
            zip.text("OEBPS/nav.xhtml", nav(book))
            zip.text("OEBPS/toc.ncx", ncx(book))
            zip.text("OEBPS/content.opf", opf(book, manifest, spine))
        }
    }

    /** The chapter as XHTML body content; [saveImage] stores a local image and returns its path in the book. */
    fun chapterBody(
        chapter: Chapter,
        number: Int,
        saveImage: (String, Resource) -> String,
    ): String {
        if ('<' !in chapter.html) {
            return chapter.html
                .lines()
                .map(String::trim)
                .filter(String::isNotEmpty)
                .joinToString("\n") { "<p>${escape(it)}</p>" }
        }
        val document = Jsoup.parseBodyFragment(chapter.html)
        document.select("script, style, iframe, noscript, form, input, button").remove()
        val saved = mutableMapOf<String, String>()
        document.select("img").forEach { image ->
            val name = image.attr(LOCAL_ATTRIBUTE)
            val resource = chapter.files[name]
            if (name.isEmpty() || resource == null) {
                val alt = image.attr("alt").trim()
                if (alt.isEmpty()) image.remove() else image.replaceWith(org.jsoup.nodes.TextNode("[$alt]"))
                return@forEach
            }
            val href = saved.getOrPut(name) { saveImage(name, resource) }
            image.clearAttributes()
            image.attr("src", href)
            image.attr("alt", "")
        }
        // Event handlers and classes from the source site mean nothing in the book
        document.body().allElements.forEach { element ->
            element
                .attributes()
                .asList()
                .map { it.key }
                .filter {
                    it.startsWith(
                        "on",
                    ) ||
                        it == "class" ||
                        it == "id"
                }.forEach(element::removeAttr)
        }
        document
            .outputSettings()
            .syntax(Document.OutputSettings.Syntax.xml)
            .escapeMode(Entities.EscapeMode.xhtml)
            .charset(Charsets.UTF_8)
            .prettyPrint(false)
        return document.body().html()
    }

    private fun page(
        title: String,
        body: String,
    ) = """<?xml version="1.0" encoding="UTF-8"?>
<!DOCTYPE html>
<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">
<head>
<title>${escape(title)}</title>
<link rel="stylesheet" type="text/css" href="style.css"/>
</head>
<body>
$body
</body>
</html>
"""

    private fun nav(book: Book) =
        page(
            book.title,
            buildString {
                append("<nav epub:type=\"toc\" id=\"toc\">\n<h1>${escape(book.title)}</h1>\n<ol>\n")
                book.chapters.forEachIndexed { index, chapter ->
                    append("<li><a href=\"chapter${index + 1}.xhtml\">${escape(chapter.title)}</a></li>\n")
                }
                append("</ol>\n</nav>")
            },
        )

    private fun ncx(book: Book) =
        buildString {
            append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
            append("<ncx xmlns=\"http://www.daisy.org/z3986/2005/ncx/\" version=\"2005-1\">\n")
            append("<head><meta name=\"dtb:uid\" content=\"${escape(book.identifier)}\"/></head>\n")
            append("<docTitle><text>${escape(book.title)}</text></docTitle>\n<navMap>\n")
            book.chapters.forEachIndexed { index, chapter ->
                val n = index + 1
                append("<navPoint id=\"nav$n\" playOrder=\"$n\"><navLabel><text>${escape(chapter.title)}</text></navLabel>")
                append("<content src=\"chapter$n.xhtml\"/></navPoint>\n")
            }
            append("</navMap>\n</ncx>\n")
        }

    private fun opf(
        book: Book,
        manifest: List<Triple<String, String, String>>,
        spine: List<String>,
    ) = buildString {
        append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        append("<package xmlns=\"http://www.idpf.org/2007/opf\" version=\"3.0\" unique-identifier=\"book-id\">\n")
        append("<metadata xmlns:dc=\"http://purl.org/dc/elements/1.1/\">\n")
        append("<dc:identifier id=\"book-id\">${escape(book.identifier)}</dc:identifier>\n")
        append("<dc:title>${escape(book.title)}</dc:title>\n")
        append("<dc:language>${escape(book.language)}</dc:language>\n")
        book.authors.forEach { append("<dc:creator>${escape(it)}</dc:creator>\n") }
        book.description?.takeIf { it.isNotBlank() }?.let { append("<dc:description>${escape(it)}</dc:description>\n") }
        append("<meta property=\"dcterms:modified\">${book.modified}</meta>\n")
        if (book.cover != null) append("<meta name=\"cover\" content=\"cover-image\"/>\n")
        append("</metadata>\n<manifest>\n")
        append("<item id=\"nav\" href=\"nav.xhtml\" media-type=\"application/xhtml+xml\" properties=\"nav\"/>\n")
        append("<item id=\"ncx\" href=\"toc.ncx\" media-type=\"application/x-dtbncx+xml\"/>\n")
        append("<item id=\"style\" href=\"style.css\" media-type=\"text/css\"/>\n")
        manifest.forEach { (id, href, type) ->
            val properties = if (id == "cover-image") " properties=\"cover-image\"" else ""
            append("<item id=\"$id\" href=\"${escape(href)}\" media-type=\"$type\"$properties/>\n")
        }
        append("</manifest>\n<spine toc=\"ncx\">\n")
        spine.forEach { append("<itemref idref=\"$it\"/>\n") }
        append("</spine>\n</package>\n")
    }

    private fun extension(mediaType: String) =
        when (mediaType) {
            "image/png" -> "png"
            "image/gif" -> "gif"
            "image/webp" -> "webp"
            "image/svg+xml" -> "svg"
            else -> "jpg"
        }

    fun escape(text: String) =
        text
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

    private fun ZipOutputStream.text(
        name: String,
        text: String,
    ) = bytes(name, text.toByteArray(Charsets.UTF_8))

    private fun ZipOutputStream.bytes(
        name: String,
        bytes: ByteArray,
    ) {
        putNextEntry(ZipEntry(name))
        write(bytes)
        closeEntry()
    }

    private val CONTAINER =
        """<?xml version="1.0" encoding="UTF-8"?>
<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">
<rootfiles>
<rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>
</rootfiles>
</container>
"""

    private const val STYLE =
        "body { margin: 0 5%; line-height: 1.5; }\np { margin: 0 0 0.8em; }\n" +
            "img { max-width: 100%; height: auto; }\n.cover { text-align: center; }\n.cover img { max-height: 100%; }\n"
}
// 8SIX <--
