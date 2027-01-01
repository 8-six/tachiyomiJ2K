package eu.kanade.tachiyomi.data.download

import android.app.Application
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.merge.MergedChapterPath
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.download.ChapterContentSource
import eu.kanade.tachiyomi.core.download.ChapterDownloadSource
import eu.kanade.tachiyomi.core.download.DownloadKey
import eu.kanade.tachiyomi.core.download.DownloadTarget
import eu.kanade.tachiyomi.core.download.RemoteFile
import eu.kanade.tachiyomi.data.extension.SourcesReady
import eu.kanade.tachiyomi.data.reader.NovelLocalImages
import eu.kanade.tachiyomi.data.source.SourceEntries
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.SourceRegistry
import eu.kanade.tachiyomi.extension.extensionCall
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Response
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Resolves and downloads manga pages and novel HTML through the sources registered in [SourceRegistry]. Suspend source
 * APIs are called from the injected IO dispatcher; the synchronous [ChapterDownloadSource] methods are not used by
 * [eu.kanade.tachiyomi.core.download.DownloadManager] and fail loudly if a caller takes that path.
 */
@SingleIn(AppScope::class)
@Inject
@Suppress("TooManyFunctions") // Resolution and loading for both media kinds share URL, HTTP and prefetch helpers.
class AppChapterDownloadSource(
    application: Application,
    private val sources: SourceRegistry,
    private val networkHelper: NetworkHelper,
    private val sourcesReady: SourcesReady,
    private val entries: SourceEntries,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : ChapterDownloadSource {
    private val prefetchRoot = File(application.cacheDir, PREFETCH_DIR)
    private val prefetched = ConcurrentHashMap<DownloadKey, File>()
    private val resolvedPages = ResolvedPages()

    init {
        prefetchRoot.deleteRecursively()
    }

    override fun resolve(target: DownloadTarget): ChapterContentSource? =
        throw UnsupportedOperationException("Synchronous download sources are not supported")

    override fun load(url: String): ByteArray =
        throw UnsupportedOperationException("Synchronous download sources are not supported")

    override suspend fun resolveContent(target: DownloadTarget): ChapterContentSource? =
        withContext(ioDispatcher) {
            sourcesReady.await()

            val origin = memberOrigin(target)

            when (val source = sources.get(origin.memberKey.sourceId)) {
                is NovelTextSource -> resolveNovel(source = source, target = target, origin = origin)
                is HttpSource -> resolveManga(source = source, target = target, origin = origin)
                else -> null
            }
        }

    override suspend fun loadContent(
        url: String,
        target: DownloadTarget,
    ): ByteArray =
        withContext(ioDispatcher) {
            if (url == NOVEL_DOCUMENT_URL || url.startsWith(NOVEL_RESOURCE_PREFIX)) {
                val name = if (url == NOVEL_DOCUMENT_URL) CONTENT_HTML else url.removePrefix(NOVEL_RESOURCE_PREFIX)

                readPrefetched(target = target, name = name)
            } else {
                val source = sources.get(memberOrigin(target).memberKey.sourceId)

                if (source !is HttpSource) throw IOException("No content source for ${target.chapter.title}")

                val page =
                    resolvedPages.find(key = target.key, url = url)
                        ?: throw IOException("Missing resolved page for ${target.chapter.title}")

                extensionCall { fetchPage(source = source, page = page) }
            }
        }

    private suspend fun resolveManga(
        source: HttpSource,
        target: DownloadTarget,
        origin: MergedChapterPath.Origin,
    ): ChapterContentSource.Manga {
        val chapter = sChapter(target = target, origin = origin)
        val pages =
            sourceCall("Cannot load the page list for ${target.chapter.title}") {
                source.getPageList(chapter)
            }

        val urls =
            pages.mapIndexed { index, page ->
                resolvePageUrl(source = source, page = page, target = target, pageNumber = index + 1)
            }

        resolvedPages.keep(key = target.key, pages = pages)

        val digits = maxOf(a = DEFAULT_DIGITS, b = urls.size.toString().length)
        val files =
            urls.mapIndexed { index, url ->
                val name =
                    String.format(Locale.ROOT, "%0${digits}d.%s", index + 1, imageExtension(url = url, mime = null))

                RemoteFile(url = ResolvedPages.urlOf(index), fileName = name)
            }

        return ChapterContentSource.Manga(pages = files)
    }

    private suspend fun resolveNovel(
        source: NovelTextSource,
        target: DownloadTarget,
        origin: MergedChapterPath.Origin,
    ): ChapterContentSource.Novel {
        val chapter = sChapter(target = target, origin = origin)
        val html =
            sourceCall("Cannot load the chapter text for ${target.chapter.title}") {
                source.getChapterText(chapter)
            }

        val htmlBytes = html.toByteArray(Charsets.UTF_8)

        if (htmlBytes.size > MAX_FILE_BYTES) {
            throw IOException("Chapter text for ${target.chapter.title} exceeds $MAX_FILE_BYTES bytes")
        }

        val directory = prefetchDirectory(target)
        var isResolved = false

        try {
            val content =
                resolveNovelContent(
                    source = source,
                    html = String(htmlBytes, Charsets.UTF_8),
                    directory = directory,
                    baseUrl = novelBaseUrl(source = source, chapterPath = origin.chapterPath),
                )

            isResolved = true

            return content
        } finally {
            if (!isResolved) cleanupPrefetched(target = target, directory = directory)
        }
    }

    private suspend fun resolveNovelContent(
        source: NovelTextSource,
        html: String,
        directory: File,
        baseUrl: String?,
    ): ChapterContentSource.Novel {
        if ('<' !in html) {
            writePrefetched(directory = directory, name = CONTENT_HTML, bytes = html.toByteArray(Charsets.UTF_8))

            return ChapterContentSource.Novel(
                document = RemoteFile(url = NOVEL_DOCUMENT_URL, fileName = CONTENT_HTML),
            )
        }

        val document = parseHtml(html = html, baseUrl = baseUrl)
        val resources = mutableListOf<RemoteFile>()
        var imageIndex = 0

        for (image in document.body().select("img")) {
            currentCoroutineContext().ensureActive()
            val url = novelImageUrl(image)

            if (url != null) {
                val currentIndex = imageIndex

                imageIndex += 1
                val fetched = fetchNovelImage(source = source, url = url)

                if (fetched != null) {
                    val name = String.format(Locale.ROOT, "image_%03d.%s", currentIndex + 1, fetched.second)

                    writePrefetched(directory = directory, name = name, bytes = fetched.first)

                    for (attribute in LAZY_ATTRIBUTES) {
                        image.removeAttr(attribute)
                    }

                    image.attr("src", url)
                    image.attr(NovelLocalImages.LOCAL_IMAGE_ATTRIBUTE, name)
                    resources += RemoteFile(url = "$NOVEL_RESOURCE_PREFIX$name", fileName = name)
                }
            }
        }

        writePrefetched(
            directory = directory,
            name = CONTENT_HTML,
            bytes = document.body().html().toByteArray(Charsets.UTF_8),
        )

        return ChapterContentSource.Novel(
            document = RemoteFile(url = NOVEL_DOCUMENT_URL, fileName = CONTENT_HTML),
            resources = resources,
        )
    }

    private suspend fun fetchNovelImage(
        source: NovelTextSource,
        url: String,
    ): Pair<ByteArray, String>? =
        try {
            val httpSource = source as? HttpSource
            val client = extensionCall { httpSource?.client } ?: networkHelper.client
            val headers = extensionCall { httpSource?.headers } ?: Headers.Builder().build()

            fetchImageBytes(client = client, headers = headers, url = url).let { (bytes, mime) ->
                bytes to imageExtension(url = url, mime = mime)
            }
        } catch (error: CancellationException) {
            throw error
        } catch (_: Exception) {
            null
        }

    // Through getImage, as the reader does: an extension may build the request itself, as MangaDex does with a page
    // whose image URL is only a path.
    @Suppress("MissingUseCall") // getImage returns the response closed by use below.
    private suspend fun fetchPage(
        source: HttpSource,
        page: Page,
    ): ByteArray {
        val label = page.imageUrl.orEmpty()
        val response =
            try {
                source.getImage(page)
            } catch (error: IllegalArgumentException) {
                throw IOException("Invalid image URL: $label", error)
            } catch (error: HttpException) {
                throw IOException("HTTP ${error.code} for $label", error)
            }

        return response.use { received -> readWithLimit(response = received, label = label) }
    }

    @Suppress("MissingUseCall") // awaitSuccess returns the response closed by use below.
    private suspend fun fetchImageBytes(
        client: OkHttpClient,
        headers: Headers,
        url: String,
    ): Pair<ByteArray, String?> {
        val call =
            try {
                client.newCall(GET(url, headers))
            } catch (error: IllegalArgumentException) {
                throw IOException("Invalid image URL: $url", error)
            }

        val response =
            try {
                call.awaitSuccess()
            } catch (error: HttpException) {
                throw IOException("HTTP ${error.code} for $url", error)
            }

        return response.use { received ->
            val contentType = received.body.contentType()
            val mime = contentType?.run { toString().substringBefore(';').trim().lowercase() }

            readWithLimit(response = received, label = url) to mime
        }
    }

    private fun readWithLimit(
        response: Response,
        label: String,
    ): ByteArray {
        val length = response.body.contentLength()

        if (length > MAX_FILE_BYTES) throw IOException("$label exceeds $MAX_FILE_BYTES bytes")

        val output = ByteArrayOutputStream()
        val buffer = ByteArray(READ_BUFFER_BYTES)
        var total = 0L

        response.body.byteStream().use { input ->
            while (true) {
                val read = input.read(buffer)

                if (read == -1) break

                total += read

                if (total > MAX_FILE_BYTES) throw IOException("$label exceeds $MAX_FILE_BYTES bytes")

                output.write(buffer, 0, read)
            }
        }

        return output.toByteArray()
    }

    private fun prefetchDirectory(target: DownloadTarget): File {
        val directory = File(prefetchRoot, prefetchName(target))

        prefetched.remove(target.key)?.deleteRecursively()
        directory.deleteRecursively()
        prefetched[target.key] = directory

        return directory
    }

    private fun prefetchName(target: DownloadTarget): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "${target.key.sourceId}\n${target.key.workPath}\n${target.key.chapterPath}"

        return digest.digest(input.toByteArray(Charsets.UTF_8)).joinToString(separator = "") { byte ->
            "%02x".format(Locale.ROOT, byte.toInt() and BYTE_MASK)
        }
    }

    private fun cleanupPrefetched(
        target: DownloadTarget,
        directory: File,
    ) {
        directory.deleteRecursively()
        prefetched.remove(target.key, directory)
    }

    private fun writePrefetched(
        directory: File,
        name: String,
        bytes: ByteArray,
    ) {
        if (!directory.isDirectory && !directory.mkdirs()) {
            throw IOException("Cannot create prefetch folder: ${directory.path}")
        }

        File(directory, name).writeBytes(bytes)
    }

    private fun readPrefetched(
        target: DownloadTarget,
        name: String,
    ): ByteArray {
        validatePrefetchedName(name)
        val directory =
            prefetched[target.key] ?: throw IOException("Missing prefetched chapter for ${target.chapter.title}")
        val file = File(directory, name)

        if (!file.isFile) throw IOException("Missing prefetched file: $name")

        val bytes = file.readBytes()

        file.delete()

        if (directory.list().orEmpty().isEmpty()) {
            directory.delete()
            prefetched.remove(target.key)
        }

        return bytes
    }

    private fun validatePrefetchedName(name: String) {
        val isUnsafe = name.isEmpty() || name == "." || name == ".." || name.contains('/') || name.contains('\\')

        if (isUnsafe) throw IOException("Invalid prefetched file name: $name")
    }

    @Suppress("TooGenericExceptionCaught") // Extension source calls may throw any runtime exception on bad pages.
    private suspend fun <T> sourceCall(
        label: String,
        block: suspend () -> T,
    ): T =
        try {
            extensionCall { block() }
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            throw IOException(label, error)
        }

    private suspend fun resolvePageUrl(
        source: HttpSource,
        page: Page,
        target: DownloadTarget,
        pageNumber: Int,
    ): String {
        page.imageUrl?.takeIf { value -> value.isNotBlank() }?.let { direct -> return direct }

        val resolved =
            sourceCall("Cannot resolve page $pageNumber of ${target.chapter.title}") {
                source.getImageUrl(page)
            }.takeIf { value -> value.isNotBlank() }

        if (resolved == null) throw IOException("Page $pageNumber of ${target.chapter.title} has no image URL")

        page.imageUrl = resolved

        return resolved
    }

    @Suppress("DEPRECATION") // Installed extensions still read the deprecated SChapter.scanlator field.
    private suspend fun sChapter(
        target: DownloadTarget,
        origin: MergedChapterPath.Origin,
    ): SChapter =
        entries.chapter(key = origin.memberKey, chapterPath = origin.chapterPath).apply {
            name = target.chapter.title
            scanlator = target.chapter.scanlator
            scanlators = listOfNotNull(target.chapter.scanlator)
        }

    // A merged work's chapter downloads through its member's source; the files stay under the merged work.
    private fun memberOrigin(target: DownloadTarget): MergedChapterPath.Origin =
        MergedChapterPath.resolve(
            workKey = WorkKey(sourceId = target.work.source.id, path = target.work.path),
            chapterPath = target.chapter.path,
        )

    private fun novelBaseUrl(
        source: NovelTextSource,
        chapterPath: String,
    ): String? {
        if (chapterPath.startsWith("http://") || chapterPath.startsWith("https://")) return chapterPath

        return (source as? HttpSource)?.baseUrl
    }

    private fun parseHtml(
        html: String,
        baseUrl: String?,
    ): Document =
        if (baseUrl == null) {
            Jsoup.parseBodyFragment(html)
        } else {
            Jsoup.parseBodyFragment(html, baseUrl)
        }

    private fun novelImageUrl(image: Element): String? =
        (LAZY_ATTRIBUTES + "src").firstNotNullOfOrNull { attribute ->
            image
                .attr(attribute)
                .trim()
                .takeIf { value -> value.isNotEmpty() && !value.startsWith("data:") }
                ?.let { value ->
                    if (image.baseUri().isNotEmpty()) image.absUrl(attribute).ifEmpty { value } else value
                }
        }

    private fun imageExtension(
        url: String,
        mime: String?,
    ): String {
        val fromMime =
            when (mime) {
                "image/jpeg", "image/jpg" -> "jpg"
                "image/png" -> "png"
                "image/gif" -> "gif"
                "image/webp" -> "webp"
                "image/avif" -> "avif"
                "image/bmp" -> "bmp"
                else -> null
            }

        if (fromMime != null) return fromMime

        val path = url.substringBefore('?').substringBefore('#')
        val fromUrl = path.substringAfterLast('.', "").lowercase()

        return if (fromUrl in ALLOWED_IMAGE_EXTENSIONS) fromUrl else DEFAULT_IMAGE_EXTENSION
    }

    private companion object {
        const val PREFETCH_DIR = "download-prefetch"
        const val CONTENT_HTML = "content.html"
        const val NOVEL_DOCUMENT_URL = "tachi-novel:document"
        const val NOVEL_RESOURCE_PREFIX = "tachi-novel:resource:"
        const val DEFAULT_DIGITS = 3
        const val DEFAULT_IMAGE_EXTENSION = "jpg"
        const val MAX_FILE_BYTES = 16L * 1024 * 1024
        val ALLOWED_IMAGE_EXTENSIONS: Set<String> = setOf("jpg", "jpeg", "png", "webp", "gif", "bmp", "avif")
        const val READ_BUFFER_BYTES = 8 * 1024
        const val BYTE_MASK = 0xff
        val LAZY_ATTRIBUTES: List<String> = listOf("data-src", "data-lazy-src", "data-original")
    }
}
