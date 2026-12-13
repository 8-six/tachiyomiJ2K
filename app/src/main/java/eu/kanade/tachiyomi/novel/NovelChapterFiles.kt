package eu.kanade.tachiyomi.novel

import android.content.Context
import com.hippo.unifile.UniFile
import kotlinx.coroutines.CancellationException
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.File
import java.util.zip.ZipInputStream

// 8SIX -->

/**
 * Files of a downloaded novel chapter: `content.html` (the chapter HTML from the source) and its images. Each saved image
 * keeps its original `src` and gets [LOCAL_ATTRIBUTE] with its file name, so the reader can point it at the local copy,
 * or fall back to the network when the copy is missing.
 */
object NovelChapterFiles {
    const val CONTENT = "content.html"
    const val LOCAL_ATTRIBUTE = "data-novel-local"

    private val LAZY_ATTRIBUTES = listOf("data-src", "data-lazy-src", "data-original")

    /** Images of [html] in document order, as absolute URLs. */
    fun imageUrls(
        html: String,
        baseUrl: String?,
    ): List<String> {
        if ('<' !in html) return emptyList()
        return parse(html, baseUrl).body().select("img").mapNotNull { imageUrl(it) }
    }

    /**
     * Calls [save] for each image (its index and URL) and marks those it saved (it returns the file name, or null to keep
     * the image online). Plain text comes back unchanged.
     */
    suspend fun localizeImages(
        html: String,
        baseUrl: String?,
        save: suspend (index: Int, url: String) -> String?,
    ): String {
        if ('<' !in html) return html
        val document = parse(html, baseUrl)
        var index = 0
        for (image in document.body().select("img")) {
            val url = imageUrl(image) ?: continue
            val name =
                try {
                    save(index++, url)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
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
            val name = image.attr(LOCAL_ATTRIBUTE)
            if (name.isEmpty() || name == "." || name == ".." || '/' in name || '\\' in name) return@forEach
            val uri = uriOf(name) ?: return@forEach
            LAZY_ATTRIBUTES.forEach(image::removeAttr)
            image.attr("src", uri)
        }
        return document.body().html()
    }

    /**
     * Reads a downloaded chapter: a folder, or an archive (`.cbz`) whose images are unpacked to [Context.getCacheDir].
     * Returns null when [chapter] has no `content.html`.
     */
    fun read(
        context: Context,
        chapter: UniFile,
        chapterId: Long,
        onLocalResource: (String) -> Unit = {},
    ): String? {
        if (chapter.isDirectory) {
            val html = chapter.findFile(CONTENT)?.openInputStream()?.use { it.readBytes().toString(Charsets.UTF_8) } ?: return null
            return resolveLocalImages(html) { name ->
                chapter
                    .findFile(name)
                    ?.takeIf { it.isFile }
                    ?.uri
                    ?.toString()
                    ?.also(onLocalResource)
            }
        }
        val images = File(context.cacheDir, "novel_downloads/$chapterId/${chapter.lastModified()}-${chapter.length()}")
        var html: String? = null
        ZipInputStream(chapter.openInputStream()).use { zip ->
            generateSequence { zip.nextEntry }.forEach { entry ->
                val name = File(entry.name).name
                when {
                    entry.isDirectory -> Unit
                    name == CONTENT -> html = zip.readBytes().toString(Charsets.UTF_8)
                    name.isEmpty() || name == "." || name == ".." -> Unit
                    else -> {
                        images.mkdirs()
                        val target = File(images, name)
                        if (!target.isFile) {
                            val temporary = File.createTempFile("image-", ".tmp", images)
                            try {
                                temporary.outputStream().use { zip.copyTo(it) }
                                check(temporary.renameTo(target))
                            } finally {
                                temporary.delete()
                            }
                        }
                    }
                }
            }
        }
        return html?.let { text ->
            resolveLocalImages(text) { name ->
                File(images, name)
                    .takeIf { it.isFile }
                    ?.toURI()
                    ?.toASCIIString()
                    ?.also(onLocalResource)
            }
        }
    }

    /** Every file of a downloaded chapter, folder or archive, by name. */
    fun readEntries(chapter: UniFile): Map<String, ByteArray> {
        if (chapter.isDirectory) {
            return chapter
                .listFiles()
                .orEmpty()
                .filter { it.isFile && it.name != null }
                .associate { file -> file.name!! to file.openInputStream().use { it.readBytes() } }
        }
        val entries = mutableMapOf<String, ByteArray>()
        ZipInputStream(chapter.openInputStream()).use { zip ->
            generateSequence { zip.nextEntry }.filterNot { it.isDirectory }.forEach { entries[File(it.name).name] = zip.readBytes() }
        }
        return entries
    }

    private fun parse(
        html: String,
        baseUrl: String?,
    ): Document = if (baseUrl != null) Jsoup.parseBodyFragment(html, baseUrl) else Jsoup.parseBodyFragment(html)

    private fun imageUrl(image: org.jsoup.nodes.Element): String? =
        (LAZY_ATTRIBUTES + "src").firstNotNullOfOrNull { attribute ->
            image.attr(attribute).trim().takeIf { it.isNotEmpty() && !it.startsWith("data:") }?.let {
                if (image.baseUri().isNotEmpty()) image.absUrl(attribute).ifEmpty { it } else it
            }
        }
}
// 8SIX <--
