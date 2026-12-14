@file:Suppress(
    "BooleanPropertyNaming",
    "ComplexInterface",
    "DEPRECATION",
) // Legacy interface members and their JVM names are fixed by the extension ABI.

package eu.kanade.tachiyomi.source

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import eu.kanade.tachiyomi.source.model.SMangaUpdate
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope
import rx.Observable

interface Source {
    val id: Long

    val name: String

    @Deprecated("Use the language API instead", ReplaceWith("language"))
    val lang: String
        get() = ""

    val language: String
        get() = lang

    val supportsLatest: Boolean

    fun getFilterList(): FilterList = FilterList()

    suspend fun getPopularManga(page: Int): MangasPage

    suspend fun getLatestUpdates(page: Int): MangasPage

    suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage

    suspend fun getMangaDetails(manga: SManga): SManga = fetchMangaDetails(manga).awaitSingle()

    suspend fun getChapterList(manga: SManga): List<SChapter> = fetchChapterList(manga).awaitSingle()

    suspend fun getPageList(chapter: SChapter): List<Page> = fetchPageList(chapter).awaitSingle()

    suspend fun getMangaUpdate(
        manga: SManga,
        chapters: List<SChapter>,
        fetchDetails: Boolean,
        fetchChapters: Boolean,
    ): SMangaUpdate =
        supervisorScope {
            val mangaTask = if (fetchDetails) async { getMangaDetails(manga) } else null
            val chaptersTask = if (fetchChapters) async { getChapterList(manga) } else null
            val updatedManga = mangaTask?.await() ?: manga
            val updatedChapters = chaptersTask?.await() ?: chapters

            SMangaUpdate(manga = updatedManga, chapters = updatedChapters, related = null)
        }

    @Deprecated("Use the non-RxJava API instead", ReplaceWith("getMangaDetails"))
    fun fetchMangaDetails(manga: SManga): Observable<SManga> = error(NOT_USED)

    @Deprecated("Use the non-RxJava API instead", ReplaceWith("getChapterList"))
    fun fetchChapterList(manga: SManga): Observable<List<SChapter>> = error(NOT_USED)

    @Deprecated("Use the non-RxJava API instead", ReplaceWith("getPageList"))
    fun fetchPageList(chapter: SChapter): Observable<List<Page>> = error(NOT_USED)
}

fun Source.preferenceKey(): String = "source_$id"

private const val NOT_USED = "Not used"
