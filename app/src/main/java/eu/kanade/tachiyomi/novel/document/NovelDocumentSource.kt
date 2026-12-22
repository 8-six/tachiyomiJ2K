package eu.kanade.tachiyomi.novel.document

import eu.kanade.tachiyomi.novel.epub.NovelCss
import eu.kanade.tachiyomi.novel.runtime.NovelPluginException
import eu.kanade.tachiyomi.novel.text.NovelChapterParser
import eu.kanade.tachiyomi.novel.text.NovelImageBlock
import eu.kanade.tachiyomi.novel.text.NovelTextualBlock
import eu.kanade.tachiyomi.source.model.SChapter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Headers
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.jsoup.Jsoup
import java.io.FileNotFoundException
import java.io.IOException
import java.net.SocketTimeoutException

// 8SIX -->

internal enum class ChapterLoadPurpose { READ, DOWNLOAD, RELOAD, PREVIEW }

internal data class ChapterLoadOptions(
    val purpose: ChapterLoadPurpose = ChapterLoadPurpose.READ,
    val inputRevision: String? = null,
)

internal enum class ChapterFailureKind {
    EMPTY,
    INVALID,
    PROTECTED,
    AUTHENTICATION,
    CHALLENGE,
    REMOVED,
    RATE_LIMITED,
    UNAVAILABLE,
    TIMEOUT,
    PLUGIN,
}

internal data class ChapterFailure(
    val kind: ChapterFailureKind,
    val cause: Exception? = null,
)

internal class InvalidChapterResponse : Exception()

internal class ProtectedChapter : Exception()

internal enum class ChapterWarning { RELOAD_FAILED, SCRIPT_FAILED }

internal sealed interface NovelChapterResult {
    data class Ready(
        val document: NovelChapterDocument,
        val warnings: List<ChapterWarning> = emptyList(),
        val snapshot: ChapterHtml,
    ) : NovelChapterResult

    data class Failed(
        val failure: ChapterFailure,
    ) : NovelChapterResult
}

internal sealed interface NovelResourceResult {
    data class Reference(
        val uri: String,
        val headers: Headers? = null,
    ) : NovelResourceResult

    data object Missing : NovelResourceResult
}

internal interface NovelDocumentSource {
    suspend fun loadChapter(
        chapter: SChapter,
        options: ChapterLoadOptions,
    ): NovelChapterResult

    suspend fun loadResource(key: ResourceKey): NovelResourceResult
}

/** A transient provider response. Only the provider can grant a local image or font URI. */
internal data class ChapterHtml(
    val html: String,
    val baseUrl: String? = null,
    val localResources: Set<String> = emptySet(),
)

/** One load owns its resource references. The normalized chapter only has opaque keys. */
internal class HtmlDocumentSource(
    private val key: ChapterKey,
    private val imageHeaders: Headers? = null,
    private val pluginCss: NovelCss? = null,
    private val transform: (suspend (String) -> String)? = null,
    private val read: suspend (SChapter) -> ChapterHtml?,
) : NovelDocumentSource {
    private var references: Map<ResourceKey, NovelResourceResult.Reference> = emptyMap()

    override suspend fun loadChapter(
        chapter: SChapter,
        options: ChapterLoadOptions,
    ): NovelChapterResult {
        references = emptyMap()
        return try {
            val raw = withContext(Dispatchers.IO) { read(chapter) } ?: return failed(ChapterFailureKind.UNAVAILABLE)
            val granted = mutableMapOf<ResourceKey, NovelResourceResult.Reference>()
            val result =
                withContext(Dispatchers.Default) {
                    if (transform == null || raw.html.isBlank() || knownError(raw.html) != null) {
                        return@withContext validate(raw, options, granted)
                    }
                    val transformed =
                        try {
                            validate(raw.copy(html = transform.invoke(raw.html)), options, granted)
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            null
                        }
                    if (transformed is NovelChapterResult.Ready) {
                        transformed.copy(snapshot = raw)
                    } else {
                        granted.clear()
                        val original = validate(raw, options, granted)
                        if (original is NovelChapterResult.Ready) {
                            original.copy(
                                warnings = listOf(ChapterWarning.SCRIPT_FAILED),
                            )
                        } else {
                            original
                        }
                    }
                }
            if (result is NovelChapterResult.Ready) references = granted.toMap()
            result
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            NovelChapterResult.Failed(ChapterFailure(classify(e), e))
        }
    }

    override suspend fun loadResource(key: ResourceKey): NovelResourceResult = references[key] ?: NovelResourceResult.Missing

    private fun validate(
        raw: ChapterHtml,
        options: ChapterLoadOptions,
        granted: MutableMap<ResourceKey, NovelResourceResult.Reference>,
    ): NovelChapterResult {
        if (raw.html.isBlank()) return failed(ChapterFailureKind.EMPTY)
        knownError(raw.html)?.let { return failed(it) }
        val base = raw.baseUrl?.toHttpUrlOrNull()
        val document =
            NovelChapterParser.parse(raw.html, raw.baseUrl, key, raw.localResources, options.inputRevision, pluginCss) { resource, uri ->
                val target = uri.toHttpUrlOrNull()
                val headers =
                    if (base != null &&
                        target != null &&
                        base.scheme == target.scheme &&
                        base.host == target.host &&
                        base.port == target.port
                    ) {
                        imageHeaders
                    } else {
                        null
                    }
                granted[resource] = NovelResourceResult.Reference(uri, headers)
            }
        val readable =
            document.blocks.any { block ->
                when (block) {
                    is NovelImageBlock -> true
                    is NovelTextualBlock -> document.text.substring(block.start, block.end).any { !it.isWhitespace() && !it.isISOControl() }
                    else -> false
                }
            }
        if (!readable) return failed(ChapterFailureKind.INVALID)
        return NovelChapterResult.Ready(document, snapshot = raw)
    }

    private fun failed(kind: ChapterFailureKind) = NovelChapterResult.Failed(ChapterFailure(kind))

    private fun classify(error: Exception): ChapterFailureKind =
        when {
            error is InvalidChapterResponse -> ChapterFailureKind.INVALID
            error is ProtectedChapter -> ChapterFailureKind.PROTECTED
            error is SocketTimeoutException -> ChapterFailureKind.TIMEOUT
            error is FileNotFoundException -> ChapterFailureKind.REMOVED
            error is NovelPluginException ->
                when {
                    error.code in CHALLENGE_CODES -> ChapterFailureKind.CHALLENGE
                    error.code == NovelPluginException.AUTH_REQUIRED || error.status == 401 -> ChapterFailureKind.AUTHENTICATION
                    error.status == 404 || error.status == 410 || error.code == "NotFound" -> ChapterFailureKind.REMOVED
                    error.status == 429 -> ChapterFailureKind.RATE_LIMITED
                    (error.status ?: 0) in 500..599 -> ChapterFailureKind.UNAVAILABLE
                    else -> ChapterFailureKind.PLUGIN
                }
            error is IOException -> ChapterFailureKind.UNAVAILABLE
            else -> ChapterFailureKind.PLUGIN
        }

    private fun knownError(html: String): ChapterFailureKind? {
        if ('<' !in html) return ERROR_TITLES[html.trim().lowercase()]
        // Only classify specific error page markers. A chapter can legitimately mention a captcha or a missing page.
        val page = Jsoup.parse(html)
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
        return error?.takeIf { body.length <= MAX_ERROR_TEXT_LENGTH && page.selectFirst("img[src], img[data-src]") == null }
    }

    private companion object {
        const val MAX_ERROR_TEXT_LENGTH = 300
        val CHALLENGE_CODES = setOf(NovelPluginException.CLOUDFLARE, NovelPluginException.CAPTCHA)
        val ERROR_TITLES =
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
    }
}
// 8SIX <--
