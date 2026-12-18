package eu.kanade.tachiyomi.core.novel.epub

import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Entities
import org.jsoup.nodes.TextNode
import java.io.OutputStream
import java.util.UUID
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Writes an EPUB 3 book from novel chapters: `nav.xhtml` for EPUB 3 readers and `toc.ncx` for older ones, one XHTML
 * file per chapter, its images, and an optional cover. Images that are not in [Chapter.files] are dropped (a book must
 * not load from the network); their alt text stays.
 */
object NovelEpubWriter {
    private const val LOCAL_ATTRIBUTE = "data-novel-local"

    private const val XML_DECLARATION = """<?xml version="1.0" encoding="UTF-8"?>"""
    private const val XHTML_MEDIA_TYPE = "application/xhtml+xml"
    private val UNSAFE_NAME = Regex("[^A-Za-z0-9._-]")

    private val CONTAINER =
        listOf(
            XML_DECLARATION,
            """<container version="1.0" xmlns="urn:oasis:names:tc:opendocument:xmlns:container">""",
            "<rootfiles>",
            """<rootfile full-path="OEBPS/content.opf" media-type="application/oebps-package+xml"/>""",
            "</rootfiles>",
            "</container>",
        ).joinToString(separator = "\n", postfix = "\n")

    private val STYLE =
        listOf(
            "body { margin: 0 5%; line-height: 1.5; }",
            "p { margin: 0 0 0.8em; }",
            "img { max-width: 100%; height: auto; }",
            ".cover { text-align: center; }",
            ".cover img { max-height: 100%; }",
        ).joinToString(separator = "\n", postfix = "\n")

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

    @Suppress("UseDataClass") // Data class equality would compare the bytes by reference.
    class Resource(
        val bytes: ByteArray,
        val mediaType: String,
    )

    fun write(
        book: Book,
        output: OutputStream,
    ) {
        ZipOutputStream(output).use { zip ->
            zip.mimetype()
            zip.text(name = "META-INF/container.xml", text = CONTAINER)

            val manifest = mutableListOf<Triple<String, String, String>>() // id, href, media type
            val spine = mutableListOf<String>()

            book.cover?.let { cover ->
                val href = "images/cover.${extension(cover.mediaType)}"

                zip.bytes("OEBPS/$href", cover.bytes)
                manifest += Triple(first = "cover-image", second = href, third = cover.mediaType)
                zip.text(
                    name = "OEBPS/cover.xhtml",
                    text =
                        page(
                            title = book.title,
                            body = """<div class="cover"><img src="$href" alt="${escape(book.title)}"/></div>""",
                        ),
                )
                manifest += Triple(first = "cover", second = "cover.xhtml", third = XHTML_MEDIA_TYPE)
                spine += "cover"
            }

            book.chapters.forEachIndexed { index, chapter ->
                val number = index + 1
                val body =
                    chapterBody(chapter) { name, resource ->
                        // A saved file name may hold spaces or characters unsafe in a zip path or an href.
                        val safeName = name.replace(UNSAFE_NAME, "_")
                        val href = "images/c${number}_$safeName"

                        zip.bytes("OEBPS/$href", resource.bytes)
                        manifest +=
                            Triple(
                                first = "c${number}_${safeName.replace(oldChar = '.', newChar = '_')}",
                                second = href,
                                third = resource.mediaType,
                            )
                        href
                    }

                zip
                    .text(
                        name = "OEBPS/chapter$number.xhtml",
                        text = page(title = chapter.title, body = "<h2>${escape(chapter.title)}</h2>\n$body"),
                    )
                manifest +=
                    Triple(first = "chapter$number", second = "chapter$number.xhtml", third = XHTML_MEDIA_TYPE)
                spine += "chapter$number"
            }

            zip.text(name = "OEBPS/style.css", text = STYLE)
            zip.text(name = "OEBPS/nav.xhtml", text = nav(book))
            zip.text(name = "OEBPS/toc.ncx", text = ncx(book))
            zip.text(name = "OEBPS/content.opf", text = opf(book, manifest, spine))
        }
    }

    /** The chapter as XHTML body content; [saveImage] stores a local image and returns its path in the book. */
    fun chapterBody(
        chapter: Chapter,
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

                if (alt.isEmpty()) image.remove() else image.replaceWith(TextNode("[$alt]"))
            } else {
                val href = saved.getOrPut(name) { saveImage(name, resource) }

                image.clearAttributes()
                image.attr("src", href)
                image.attr("alt", "")
            }
        }

        // Event handlers and classes from the source site mean nothing in the book
        document.body().allElements.forEach { element ->
            element
                .attributes()
                .asList()
                .map { it.key }
                .filter { key -> key.startsWith("on") || key == "class" || key == "id" }
                .forEach(element::removeAttr)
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
    ) = buildString {
        appendLine(XML_DECLARATION)
        appendLine("<!DOCTYPE html>")
        appendLine("""<html xmlns="http://www.w3.org/1999/xhtml" xmlns:epub="http://www.idpf.org/2007/ops">""")
        appendLine("<head>")
        appendLine("<title>${escape(title)}</title>")
        appendLine("""<link rel="stylesheet" type="text/css" href="style.css"/>""")
        appendLine("</head>")
        appendLine("<body>")
        appendLine(body)
        appendLine("</body>")
        appendLine("</html>")
    }

    private fun nav(book: Book) =
        page(
            title = book.title,
            body =
                buildString {
                    appendLine("""<nav epub:type="toc" id="toc">""")
                    appendLine("<h1>${escape(book.title)}</h1>")
                    appendLine("<ol>")
                    book.chapters.forEachIndexed { index, chapter ->
                        appendLine("""<li><a href="chapter${index + 1}.xhtml">${escape(chapter.title)}</a></li>""")
                    }

                    append("</ol>\n</nav>")
                },
        )

    private fun ncx(book: Book) =
        buildString {
            appendLine(XML_DECLARATION)
            appendLine("""<ncx xmlns="http://www.daisy.org/z3986/2005/ncx/" version="2005-1">""")
            appendLine("""<head><meta name="dtb:uid" content="${escape(book.identifier)}"/></head>""")
            append("<docTitle><text>${escape(book.title)}</text></docTitle>\n<navMap>\n")
            book.chapters.forEachIndexed { index, chapter ->
                val number = index + 1

                append("""<navPoint id="nav$number" playOrder="$number">""")
                append("<navLabel><text>${escape(chapter.title)}</text></navLabel>")
                appendLine("""<content src="chapter$number.xhtml"/></navPoint>""")
            }

            append("</navMap>\n</ncx>\n")
        }

    private fun opf(
        book: Book,
        manifest: List<Triple<String, String, String>>,
        spine: List<String>,
    ) = buildString {
        appendLine(XML_DECLARATION)
        appendLine("""<package xmlns="http://www.idpf.org/2007/opf" version="3.0" unique-identifier="book-id">""")
        appendLine("""<metadata xmlns:dc="http://purl.org/dc/elements/1.1/">""")
        appendLine("""<dc:identifier id="book-id">${escape(book.identifier)}</dc:identifier>""")
        appendLine("<dc:title>${escape(book.title)}</dc:title>")
        appendLine("<dc:language>${escape(book.language)}</dc:language>")
        book.authors.forEach { appendLine("<dc:creator>${escape(it)}</dc:creator>") }
        book.description
            ?.takeIf { it.isNotBlank() }
            ?.let { appendLine("<dc:description>${escape(it)}</dc:description>") }

        appendLine("""<meta property="dcterms:modified">${book.modified}</meta>""")

        if (book.cover != null) appendLine("""<meta name="cover" content="cover-image"/>""")
        append("</metadata>\n<manifest>\n")
        appendLine("""<item id="nav" href="nav.xhtml" media-type="application/xhtml+xml" properties="nav"/>""")
        appendLine("""<item id="ncx" href="toc.ncx" media-type="application/x-dtbncx+xml"/>""")
        appendLine("""<item id="style" href="style.css" media-type="text/css"/>""")
        manifest.forEach { (id, href, type) ->
            val properties = if (id == "cover-image") " properties=\"cover-image\"" else ""

            appendLine("""<item id="$id" href="${escape(href)}" media-type="$type"$properties/>""")
        }

        appendLine("</manifest>")
        appendLine("""<spine toc="ncx">""")
        spine.forEach { appendLine("""<itemref idref="$it"/>""") }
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
            .replace(oldValue = "&", newValue = "&amp;")
            .replace(oldValue = "<", newValue = "&lt;")
            .replace(oldValue = ">", newValue = "&gt;")
            .replace(oldValue = "\"", newValue = "&quot;")

    // The mimetype entry comes first and is stored, so tools can detect the format.
    private fun ZipOutputStream.mimetype() {
        val mimetype = "application/epub+zip".toByteArray()
        val checksum = CRC32().apply { update(mimetype) }.value

        putNextEntry(
            ZipEntry("mimetype").apply {
                method = ZipEntry.STORED
                size = mimetype.size.toLong()
                compressedSize = mimetype.size.toLong()
                crc = checksum
            },
        )
        write(mimetype)
        closeEntry()
    }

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
}
