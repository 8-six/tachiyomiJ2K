package eu.kanade.tachiyomi.source.local

import org.jsoup.nodes.Document

/** The src of every img and the href of every SVG image of the page, in document order. */
internal fun imageSources(document: Document): List<String> {
    val sources =
        document.allElements.map { element ->
            when (element.tagName()) {
                "img" -> element.attr("src")
                "image" -> element.attr("xlink:href").ifEmpty { element.attr("href") }
                else -> ""
            }
        }

    return sources.filter { it.isNotEmpty() }
}
