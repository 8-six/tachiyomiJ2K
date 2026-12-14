package eu.kanade.tachiyomi.source.local

import org.jsoup.nodes.Document

private const val NCX = "application/x-dtbncx+xml"
private val WHITESPACE = Regex("\\s+")

/** Section titles from the EPUB 3 navigation document, or from the EPUB 2 NCX when the book has none. */
internal class EpubNavigation(
    private val packageDocument: Document,
    private val manifest: Map<String, ManifestItem>,
    private val readXml: (String) -> Document?,
) {
    fun titles(): Map<String, String> = navigationTitles().ifEmpty { ncxTitles() }

    private fun navigationTitles(): Map<String, String> {
        val titles = mutableMapOf<String, String>()
        val nav = manifest.values.firstOrNull { "nav" in it.properties.split(' ') }
        val document = nav?.let { readXml(it.path) }

        if (nav != null && document != null) {
            val toc =
                document.select("nav").firstOrNull { it.attr("epub:type") == "toc" || it.attr("role") == "doc-toc" }
                    ?: document.selectFirst("nav")

            for (link in toc?.select("a[href]").orEmpty()) {
                titles.addTitle(base = nav.path, href = link.attr("href"), title = link.text())
            }
        }

        return titles
    }

    private fun ncxTitles(): Map<String, String> {
        val titles = mutableMapOf<String, String>()
        val declared = packageDocument.selectFirst("spine[toc]")?.run { manifest[attr("toc")] }
        val ncx = declared ?: manifest.values.firstOrNull { it.mediaType == NCX }
        val document = ncx?.let { readXml(it.path) }

        if (ncx != null && document != null) {
            for (point in document.select("navPoint")) {
                val label = point.selectFirst("navLabel > text")?.text().orEmpty()
                val target = point.children().firstOrNull { it.tagName().equals("content", ignoreCase = true) }
                val source = target?.attr("src").orEmpty()

                titles.addTitle(base = ncx.path, href = source, title = label)
            }
        }

        return titles
    }

    private fun MutableMap<String, String>.addTitle(
        base: String,
        href: String,
        title: String,
    ) {
        val clean = title.replace(WHITESPACE, " ").trim()

        if (href.isNotEmpty() && clean.isNotEmpty()) {
            putIfAbsent(resolveArchivePath(base = base, href = href.substringBefore('#')), clean)
        }
    }
}
