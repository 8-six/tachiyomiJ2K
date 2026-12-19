package eu.kanade.tachiyomi.core.novel.document

import eu.kanade.tachiyomi.core.novel.epub.NovelCss
import eu.kanade.tachiyomi.core.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.core.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.core.novel.text.NovelRuleBlock
import eu.kanade.tachiyomi.core.novel.text.NovelTextualBlock
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import org.jsoup.nodes.Document
import java.io.FileNotFoundException
import java.io.IOException
import java.net.SocketTimeoutException

/** One load owns its resource references. The normalized chapter only has opaque keys. */
@Suppress("LongParameterList") // Dispatchers, optional styling hooks and the reader are separate inputs of one source.
class HtmlDocumentSource(
    private val key: ChapterKey,
    private val ioDispatcher: CoroutineDispatcher,
    private val parseDispatcher: CoroutineDispatcher,
    private val imageHeaders: Headers? = null,
    private val pluginCss: NovelCss? = null,
    private val transform: (suspend (String) -> String)? = null,
    private val read: suspend (NovelChapterRef) -> ChapterHtml?,
) : NovelDocumentSource {
    private var references: Map<ResourceKey, NovelResourceResult.Reference> = emptyMap()

    @Suppress("TooGenericExceptionCaught") // read runs source code; any failure becomes a classified chapter failure.
    override suspend fun loadChapter(
        chapter: NovelChapterRef,
        options: ChapterLoadOptions,
    ): NovelChapterResult {
        references = emptyMap()

        return try {
            val raw = withContext(ioDispatcher) { read(chapter) }
            val granted = mutableMapOf<ResourceKey, NovelResourceResult.Reference>()
            val result =
                if (raw == null) {
                    failed(ChapterFailureKind.UNAVAILABLE)
                } else {
                    withContext(parseDispatcher) { parse(raw, options, granted) }
                }

            if (result is NovelChapterResult.Ready) references = granted.toMap()
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            NovelChapterResult.Failed(ChapterFailure(classify(e), e))
        }
    }

    override suspend fun loadResource(key: ResourceKey): NovelResourceResult =
        references[key] ?: NovelResourceResult.Missing

    private suspend fun parse(
        raw: ChapterHtml,
        options: ChapterLoadOptions,
        granted: MutableMap<ResourceKey, NovelResourceResult.Reference>,
    ): NovelChapterResult {
        if (transform == null || raw.html.isBlank() || knownError(raw.html) != null) {
            return validate(raw, options, granted)
        }

        val transformed = validateTransformed(raw = raw, options = options, granted = granted, transform = transform)

        return if (transformed is NovelChapterResult.Ready) {
            transformed.copy(snapshot = raw)
        } else {
            validateWithoutScript(raw, options, granted)
        }
    }

    // A failing plugin script must not hide a chapter whose own HTML is readable.
    private suspend fun validateTransformed(
        raw: ChapterHtml,
        options: ChapterLoadOptions,
        granted: MutableMap<ResourceKey, NovelResourceResult.Reference>,
        transform: suspend (String) -> String,
    ): NovelChapterResult? =
        try {
            validate(raw.copy(html = transform.invoke(raw.html)), options, granted)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

    private fun validateWithoutScript(
        raw: ChapterHtml,
        options: ChapterLoadOptions,
        granted: MutableMap<ResourceKey, NovelResourceResult.Reference>,
    ): NovelChapterResult {
        granted.clear()
        val original = validate(raw, options, granted)

        return if (original is NovelChapterResult.Ready) {
            original.copy(warnings = listOf(ChapterWarning.SCRIPT_FAILED))
        } else {
            original
        }
    }

    private fun validate(
        raw: ChapterHtml,
        options: ChapterLoadOptions,
        granted: MutableMap<ResourceKey, NovelResourceResult.Reference>,
    ): NovelChapterResult {
        val error = if (raw.html.isBlank()) ChapterFailureKind.EMPTY else knownError(raw.html)

        if (error != null) return failed(error)
        val base = raw.baseUrl?.toHttpUrlOrNull()
        val document =
            NovelChapterParser
                .parse(
                    html = raw.html,
                    baseUrl = raw.baseUrl,
                    key = key,
                    localResources = raw.localResources,
                    inputRevision = options.inputRevision,
                    pluginCss = pluginCss,
                ) {
                    resource,
                    uri,
                    ->
                    val target = uri.toHttpUrlOrNull()
                    val isSameOrigin = base != null && target != null && base.isSameOrigin(target)
                    val headers = if (isSameOrigin) imageHeaders else null

                    granted[resource] = NovelResourceResult.Reference(uri, headers)
                }

        return if (document.hasReadableContent()) {
            NovelChapterResult.Ready(document, snapshot = raw)
        } else {
            failed(ChapterFailureKind.INVALID)
        }
    }
}

private const val MAX_ERROR_TEXT_LENGTH = 300
private const val HTTP_UNAUTHORIZED = 401
private const val HTTP_TOO_MANY_REQUESTS = 429
private val SERVER_ERROR_CODES = 500..599
private val GONE_CODES = setOf(404, 410)
private val ERROR_TITLES =
    mapOf(
        "just a moment..." to ChapterFailureKind.CHALLENGE,
        "attention required! | cloudflare" to ChapterFailureKind.CHALLENGE,
        "404 not found" to ChapterFailureKind.REMOVED,
        "410 gone" to ChapterFailureKind.REMOVED,
        "chapter not found" to ChapterFailureKind.REMOVED,
        "this chapter has been removed" to ChapterFailureKind.REMOVED,
        "429 too many requests" to ChapterFailureKind.RATE_LIMITED,
        "503 service unavailable" to ChapterFailureKind.UNAVAILABLE,
    )

private fun failed(kind: ChapterFailureKind) = NovelChapterResult.Failed(ChapterFailure(kind))

private fun classify(error: Exception): ChapterFailureKind =
    when (error) {
        is InvalidChapterResponse -> ChapterFailureKind.INVALID
        is ProtectedChapter -> ChapterFailureKind.PROTECTED
        is SocketTimeoutException -> ChapterFailureKind.TIMEOUT
        is FileNotFoundException -> ChapterFailureKind.REMOVED
        is NovelSourceException -> classifySource(error)
        is IOException -> ChapterFailureKind.UNAVAILABLE
        else -> ChapterFailureKind.PLUGIN
    }

private fun classifySource(error: NovelSourceException): ChapterFailureKind =
    when {
        error.reason == NovelSourceException.Reason.CHALLENGE -> {
            ChapterFailureKind.CHALLENGE
        }

        error.reason == NovelSourceException.Reason.AUTHENTICATION || error.status == HTTP_UNAUTHORIZED -> {
            ChapterFailureKind.AUTHENTICATION
        }

        error.reason == NovelSourceException.Reason.NOT_FOUND || error.status in GONE_CODES -> {
            ChapterFailureKind.REMOVED
        }

        error.status == HTTP_TOO_MANY_REQUESTS -> {
            ChapterFailureKind.RATE_LIMITED
        }

        error.status in SERVER_ERROR_CODES -> {
            ChapterFailureKind.UNAVAILABLE
        }

        else -> {
            ChapterFailureKind.PLUGIN
        }
    }

private fun knownError(html: String): ChapterFailureKind? =
    if ('<' !in html) ERROR_TITLES[html.trim().lowercase()] else knownErrorPage(Jsoup.parse(html))

// Only classify specific error page markers. A chapter can legitimately mention a captcha or a missing page.
private fun knownErrorPage(page: Document): ChapterFailureKind? {
    if (page.selectFirst("#challenge-form, #cf-challenge-running, #cf-wrapper #cf-error-details") != null) {
        return ChapterFailureKind.CHALLENGE
    }

    val title = page.title().trim().lowercase()
    val body =
        page
            .body()
            .text()
            .trim()
            .lowercase()
    val error = ERROR_TITLES[title] ?: ERROR_TITLES[body]

    return error?.takeIf {
        body.length <= MAX_ERROR_TEXT_LENGTH && page.selectFirst("img[src], img[data-src]") == null
    }
}

private fun NovelChapterDocument.hasReadableContent(): Boolean =
    blocks.any { block ->
        when (block) {
            is NovelImageBlock -> {
                true
            }

            is NovelTextualBlock -> {
                text.substring(startIndex = block.start, endIndex = block.end).any {
                    !it.isWhitespace() && !it.isISOControl()
                }
            }

            is NovelRuleBlock -> {
                false
            }
        }
    }

private fun HttpUrl.isSameOrigin(other: HttpUrl): Boolean =
    scheme == other.scheme && host == other.host && port == other.port
