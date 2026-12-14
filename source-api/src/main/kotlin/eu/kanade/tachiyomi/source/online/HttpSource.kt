@file:Suppress(
    "BooleanPropertyNaming",
    "DEPRECATION",
    "OVERRIDE_DEPRECATION",
    "TooManyFunctions",
) // Legacy request, parse, and RxJava members are part of the extension ABI.

package eu.kanade.tachiyomi.source.online

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.NetworkHelper
import eu.kanade.tachiyomi.network.asObservableSuccess
import eu.kanade.tachiyomi.network.awaitSuccess
import eu.kanade.tachiyomi.network.newCachelessCallWithProgress
import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.Source
import eu.kanade.tachiyomi.source.awaitSingle
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import okhttp3.Headers
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import rx.Observable
import uy.kohesive.injekt.injectLazy
import java.net.URI
import java.net.URISyntaxException
import java.security.MessageDigest
import java.util.Locale

abstract class HttpSource : CatalogueSource {
    protected val network: NetworkHelper by injectLazy()

    abstract val baseUrl: String

    val overridesGetMangaUpdate: Boolean by lazy {
        javaClass.methods.any { method ->
            method.name == "getMangaUpdate" &&
                method.declaringClass != HttpSource::class.java &&
                method.declaringClass != CatalogueSource::class.java &&
                method.declaringClass != Source::class.java
        }
    }

    open val versionId: Int = 1

    override val id: Long by lazy { generateId(name, lang, versionId) }

    val headers: Headers by lazy { headersBuilder().build() }

    open val client: OkHttpClient
        get() = network.client

    open fun getHomeUrl(): String = baseUrl

    protected fun generateId(
        name: String,
        lang: String,
        versionId: Int,
    ): Long {
        val key = "${name.lowercase()}/$lang/$versionId"
        val bytes = MessageDigest.getInstance("MD5").digest(key.toByteArray(Charsets.UTF_8))
        var id = 0L

        for (index in 0 until ID_BYTE_COUNT) {
            val byte = bytes[index].toLong() and BYTE_MASK
            val shift = BITS_PER_BYTE * (ID_SHIFT_START - index)

            id = id or (byte shl shift)
        }

        return id and Long.MAX_VALUE
    }

    protected open fun headersBuilder(): Headers.Builder =
        Headers.Builder().apply {
            add(name = "User-Agent", value = network.defaultUserAgent)
        }

    override fun toString(): String = "$name (${lang.uppercase()})"

    override fun fetchPopularManga(page: Int): Observable<MangasPage> =
        client
            .newCall(popularMangaRequest(page))
            .asObservableSuccess()
            .map { response -> popularMangaParse(response) }

    protected open fun popularMangaRequest(page: Int): Request = throw UnsupportedOperationException()

    protected open fun popularMangaParse(response: Response): MangasPage = throw UnsupportedOperationException()

    override fun fetchSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): Observable<MangasPage> {
        val search =
            Observable.defer {
                try {
                    client.newCall(searchMangaRequest(page, query, filters)).asObservableSuccess()
                } catch (e: NoClassDefFoundError) {
                    // RxJava does not route Errors to the subscriber during global searches.
                    throw IllegalStateException("Could not create the search request", e)
                }
            }

        return search.map { response -> searchMangaParse(response) }
    }

    protected open fun searchMangaRequest(
        page: Int,
        query: String,
        filters: FilterList,
    ): Request = throw UnsupportedOperationException()

    protected open fun searchMangaParse(response: Response): MangasPage = throw UnsupportedOperationException()

    override fun fetchLatestUpdates(page: Int): Observable<MangasPage> =
        client
            .newCall(latestUpdatesRequest(page))
            .asObservableSuccess()
            .map { response -> latestUpdatesParse(response) }

    protected open fun latestUpdatesRequest(page: Int): Request = throw UnsupportedOperationException()

    protected open fun latestUpdatesParse(response: Response): MangasPage = throw UnsupportedOperationException()

    override suspend fun getMangaDetails(manga: SManga): SManga = fetchMangaDetails(manga).awaitSingle()

    override fun fetchMangaDetails(manga: SManga): Observable<SManga> =
        client
            .newCall(mangaDetailsRequest(manga))
            .asObservableSuccess()
            .map { response -> mangaDetailsParse(response).apply { initialized = true } }

    open fun mangaDetailsRequest(manga: SManga): Request = GET(baseUrl + manga.url, headers)

    protected open fun mangaDetailsParse(response: Response): SManga = throw UnsupportedOperationException()

    override suspend fun getChapterList(manga: SManga): List<SChapter> {
        if (manga.status == SManga.LICENSED) {
            throw LicensedMangaChaptersException()
        }

        return fetchChapterList(manga).awaitSingle()
    }

    override fun fetchChapterList(manga: SManga): Observable<List<SChapter>> =
        if (manga.status != SManga.LICENSED) {
            client
                .newCall(chapterListRequest(manga))
                .asObservableSuccess()
                .map { response -> chapterListParse(response) }
        } else {
            Observable.error(LicensedMangaChaptersException())
        }

    protected open fun chapterListRequest(manga: SManga): Request = GET(baseUrl + manga.url, headers)

    protected open fun chapterListParse(response: Response): List<SChapter> = throw UnsupportedOperationException()

    override suspend fun getPageList(chapter: SChapter): List<Page> = fetchPageList(chapter).awaitSingle()

    override fun fetchPageList(chapter: SChapter): Observable<List<Page>> =
        client
            .newCall(pageListRequest(chapter))
            .asObservableSuccess()
            .map { response -> pageListParse(response) }

    protected open fun pageListRequest(chapter: SChapter): Request = GET(baseUrl + chapter.url, headers)

    protected open fun pageListParse(response: Response): List<Page> = throw UnsupportedOperationException()

    open suspend fun getImageUrl(page: Page): String = fetchImageUrl(page).awaitSingle()

    open fun fetchImageUrl(page: Page): Observable<String> =
        client
            .newCall(imageUrlRequest(page))
            .asObservableSuccess()
            .map { response -> imageUrlParse(response) }

    protected open fun imageUrlRequest(page: Page): Request = GET(page.url, headers)

    protected open fun imageUrlParse(response: Response): String = throw UnsupportedOperationException()

    open suspend fun getImage(page: Page): Response =
        client
            .newCachelessCallWithProgress(imageRequest(page), page)
            .awaitSuccess()

    protected open fun imageRequest(page: Page): Request =
        GET(
            requireNotNull(page.imageUrl) { "Page ${page.url} has no image URL" },
            headers,
        )

    protected open suspend fun musicRequest(page: Page): Request =
        GET(
            requireNotNull(page.musicKey) { "Page ${page.url} has no music key" },
            headers,
        )

    fun SChapter.setUrlWithoutDomain(url: String) {
        this.url = getUrlWithoutDomain(url)
    }

    fun SManga.setUrlWithoutDomain(url: String) {
        this.url = getUrlWithoutDomain(url)
    }

    private fun getUrlWithoutDomain(orig: String): String =
        try {
            val uri = URI(orig.replace(oldValue = " ", newValue = "%20"))
            val path = uri.path ?: return orig

            buildString {
                append(path)
                uri.query?.let { append("?").append(it) }
                uri.fragment?.let { append("#").append(it) }
            }
        } catch (_: URISyntaxException) {
            orig
        }

    open fun getMangaUrl(manga: SManga): String = mangaDetailsRequest(manga).url.toString()

    open fun getChapterUrl(chapter: SChapter): String = ""

    fun getChapterUrl(
        manga: SManga?,
        chapter: SChapter,
    ): String? {
        manga ?: return null

        val chapterUrl = getUrlWithoutDomain(chapter.url)
        val mangaUrl = getMangaUrl(manga)

        return if (chapterUrl.isBlank()) {
            mangaUrl
        } else {
            fullChapterUrl(mangaUrl, chapterUrl, chapter)
        }
    }

    private fun fullChapterUrl(
        mangaUrl: String,
        chapterUrl: String,
        chapter: SChapter,
    ): String {
        val lowerUrl = baseUrl.lowercase()
        val cubariWithoutImgur = lowerUrl.contains("cubari") && !mangaUrl.contains("imgur")
        val nestedChapterSource =
            lowerUrl.contains("guya") ||
                lowerUrl.contains("danke") ||
                lowerUrl.contains("hachirumi") ||
                lowerUrl.contains("mahoushoujobu") ||
                cubariWithoutImgur

        return when {
            chapter.url.startsWith("http") -> {
                chapter.url
            }

            nestedChapterSource -> {
                mangaUrl.trimEnd('/') + "/" + chapter.chapter_number.fmt().replace(oldValue = ".", newValue = "-")
            }

            else -> {
                baseUrl + chapterUrl
            }
        }
    }

    private fun Float.fmt(): String =
        if (this == toLong().toFloat()) {
            String.format(Locale.ROOT, "%d", toLong())
        } else {
            String.format(Locale.ROOT, "%s", this)
        }

    @Deprecated("All modifications should be done when constructing the chapter")
    open fun prepareNewChapter(
        chapter: SChapter,
        manga: SManga,
    ) {
    }

    override fun getFilterList(): FilterList = FilterList()

    private companion object {
        const val ID_BYTE_COUNT = 8
        const val BYTE_MASK = 0xFFL
        const val BITS_PER_BYTE = 8
        const val ID_SHIFT_START = 7
    }
}
