package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.delay
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody

/** Serves [ExampleWorks] of one [kind] as a site would: each answer takes a moment, and nothing uses the network. */
@Suppress("DEPRECATION", "OVERRIDE_DEPRECATION") // The language of a source is still read from lang.
internal open class ExampleSource(
    override val id: Long,
    override val name: String,
    private val kind: MediaKind,
    override val lang: String = "pt-BR",
) : HttpSource() {
    override val baseUrl: String = "https://example.org"
    override val supportsLatest: Boolean = true

    private val works: List<ExampleWork>
        get() = ExampleWorks.all.filter { work -> work.kind == kind }

    override suspend fun getPopularManga(page: Int): MangasPage = answer(works.sortedByDescending { it.chapters })

    override suspend fun getLatestUpdates(page: Int): MangasPage = answer(works.sortedBy { it.lastRelease })

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage = answer(works.filter { work -> work.title.contains(query, ignoreCase = true) })

    override suspend fun getMangaDetails(manga: SManga): SManga {
        delay(ANSWER_MILLIS)

        return workAt(manga.url).toManga()
    }

    override suspend fun getChapterList(manga: SManga): List<SChapter> {
        delay(ANSWER_MILLIS)

        return workAt(manga.url).chapterList().map { chapter ->
            SChapter.create().apply {
                url = chapter.path
                name = chapter.title
                chapter_number = chapter.number.toFloat()
                date_upload = chapter.releasedAt
            }
        }
    }

    override suspend fun getPageList(chapter: SChapter): List<Page> {
        delay(ANSWER_MILLIS)

        return List(PAGES) { index -> Page(index = index, imageUrl = "$baseUrl${chapter.url}/${index + 1}") }
    }

    override suspend fun getImage(page: Page): Response {
        delay(PAGE_MILLIS)

        val address = checkNotNull(page.imageUrl)
        val (chapter, number) = address.split('/').takeLast(2).map(String::toInt)

        return Response
            .Builder()
            .request(Request.Builder().url(address).build())
            .protocol(Protocol.HTTP_1_1)
            .code(HTTP_OK)
            .message("OK")
            .body(ExamplePictures.page(chapter = chapter, page = number).toResponseBody("image/png".toMediaType()))
            .build()
    }

    override fun getMangaUrl(manga: SManga): String = baseUrl + manga.url

    override fun getFilterList(): FilterList =
        FilterList(
            Order(),
            Filter.Separator(),
            Genres(listOf("Ação", "Aventura", "Drama", "Fantasia", "Mistério", "Romance").map(::Genre)),
        )

    private suspend fun answer(works: List<ExampleWork>): MangasPage {
        delay(ANSWER_MILLIS)

        return MangasPage(works.map { work -> work.toManga() }, hasNextPage = false)
    }

    private fun workAt(path: String): ExampleWork = works.first { work -> work.path == path }

    private class Order : Filter.Sort("Ordem", arrayOf("Popularidade", "Título", "Data"), Selection(0, false))

    private class Genre(
        name: String,
    ) : Filter.TriState(name)

    private class Genres(
        genres: List<Genre>,
    ) : Filter.Group<Genre>("Gêneros", genres)

    private companion object {
        const val ANSWER_MILLIS = 350L
        const val PAGE_MILLIS = 1_600L
        const val PAGES = 9
        const val HTTP_OK = 200
    }
}
