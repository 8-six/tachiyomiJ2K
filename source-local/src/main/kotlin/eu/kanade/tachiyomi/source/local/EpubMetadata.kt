package eu.kanade.tachiyomi.source.local

import org.jsoup.Jsoup
import org.jsoup.nodes.Document

/** Reads the Dublin Core fields of the package document. [hasEntry] tells whether a path exists in the archive. */
internal fun readEpubMetadata(
    document: Document,
    manifest: Map<String, ManifestItem>,
    hasEntry: (String) -> Boolean,
): EpubBook.Metadata {
    val meta = document.selectFirst("metadata")

    fun dublinCore(name: String): List<String> {
        val elements = meta?.getElementsByTag("dc:$name").orEmpty()

        return elements.map { it.text().trim() }.filter { it.isNotEmpty() }
    }

    val coverItem = manifest.values.firstOrNull { "cover-image" in it.properties.split(' ') }
    val legacyCoverId = meta?.run { select("meta[name=cover]").attr("content") }
    val cover = coverItem?.path ?: legacyCoverId?.let { manifest[it]?.path }
    val modified = meta?.run { select("meta[property=dcterms:modified]").text().trim().takeIf { it.isNotEmpty() } }
    val layout = meta?.run { select("meta[property=rendition:layout]").text().trim() }

    return EpubBook.Metadata(
        title = dublinCore("title").firstOrNull(),
        authors = dublinCore("creator").distinct(),
        description = dublinCore("description").firstOrNull()?.let { Jsoup.parse(it).text() },
        language = dublinCore("language").firstOrNull(),
        publisher = dublinCore("publisher").firstOrNull(),
        date = dublinCore("date").firstOrNull() ?: modified,
        coverPath = cover?.takeIf { hasEntry(it) },
        isFixedLayout = layout == "pre-paginated",
    )
}
