package eu.kanade.tachiyomi.core.novel

import kotlinx.coroutines.CancellationException
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

/**
 * Files of a downloaded novel chapter: `content.html` (the chapter HTML from the source) and its images. Each saved
 * image keeps its original `src` and gets [LOCAL_ATTRIBUTE] with its file name, so the reader can point it at the local
 * copy, or fall back to the network when the copy is missing.
 */
object NovelChapterFiles {
    const val CONTENT = "content.html"
    const val LOCAL_ATTRIBUTE = "data-novel-local"

    private val LAZY_ATTRIBUTES = listOf("data-src", "data-lazy-src", "data-original")
    private val DOT_NAMES = setOf(".", "..")

    /** Images of [html] in document order, as absolute URLs. */
    fun imageUrls(
        html: String,
        baseUrl: String?,
    ): List<String> {
        if ('<' !in html) return emptyList()
        return parse(html, baseUrl).body().select("img").mapNotNull { imageUrl(it) }
    }

    /**
     * Calls [save] for each image (its index and URL) and marks those it saved (it returns the file name, or null to
     * keep the image online). Plain text comes back unchanged.
     */
    @Suppress("TooGenericExceptionCaught") // save runs caller code whose failures are not ours to classify.
    suspend fun localizeImages(
        html: String,
        baseUrl: String?,
        save: suspend (index: Int, url: String) -> String?,
    ): String {
        if ('<' !in html) return html
        val document = parse(html, baseUrl)
        val images =
            document.body().select("img").mapNotNull { image ->
                imageUrl(image)?.let { url -> image to url }
            }

        for ((index, entry) in images.withIndex()) {
            val (image, url) = entry
            val name =
                try {
                    save(index, url)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    // save is caller code (network, disk); any failure keeps that image online so the text still saves.
                    null
                } ?: continue

            LAZY_ATTRIBUTES.forEach(image::removeAttr)
            image.attr("src", url)
            image.attr(LOCAL_ATTRIBUTE, name)
        }

        return document.body().html()
    }

    /** Points saved images at [uriOf] their file name; images without a local copy stay online. */
    fun resolveLocalImages(
        html: String,
        uriOf: (String) -> String?,
    ): String {
        if (LOCAL_ATTRIBUTE !in html) return html
        val document = Jsoup.parseBodyFragment(html)

        document.body().select("img[$LOCAL_ATTRIBUTE]").forEach { image ->
            val uri = image.attr(LOCAL_ATTRIBUTE).takeIf(::isPlainFileName)?.let(uriOf)

            if (uri != null) {
                LAZY_ATTRIBUTES.forEach(image::removeAttr)
                image.attr("src", uri)
            }
        }

        return document.body().html()
    }

    private fun parse(
        html: String,
        baseUrl: String?,
    ): Document = if (baseUrl != null) Jsoup.parseBodyFragment(html, baseUrl) else Jsoup.parseBodyFragment(html)

    // The name comes from stored HTML, so it must not climb out of the chapter folder.
    private fun isPlainFileName(name: String): Boolean =
        name.isNotEmpty() && name !in DOT_NAMES && name.none { it == '/' || it == '\\' }

    private fun imageUrl(image: Element): String? =
        (LAZY_ATTRIBUTES + "src").firstNotNullOfOrNull { attribute ->
            image.attr(attribute).trim().takeIf { it.isNotEmpty() && !it.startsWith("data:") }?.let {
                if (image.baseUri().isNotEmpty()) image.absUrl(attribute).ifEmpty { it } else it
            }
        }
}
