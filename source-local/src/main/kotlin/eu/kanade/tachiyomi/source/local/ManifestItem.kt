package eu.kanade.tachiyomi.source.local

import org.jsoup.nodes.Document

internal const val XHTML = "application/xhtml+xml"

internal data class ManifestItem(
    val id: String,
    val path: String,
    val mediaType: String,
    val properties: String,
) {
    val isHtml: Boolean
        get() = mediaType == XHTML || mediaType == "text/html" || path.endsWith("html", ignoreCase = true)
}

internal fun parseManifest(
    document: Document,
    packagePath: String,
): Map<String, ManifestItem> {
    val items = mutableMapOf<String, ManifestItem>()

    for (element in document.select("manifest > item")) {
        val href = element.attr("href")

        if (href.isNotEmpty()) {
            val item =
                ManifestItem(
                    id = element.attr("id"),
                    path = resolveArchivePath(base = packagePath, href = href),
                    mediaType = element.attr("media-type"),
                    properties = element.attr("properties"),
                )

            items[item.id] = item
        }
    }

    return items
}
