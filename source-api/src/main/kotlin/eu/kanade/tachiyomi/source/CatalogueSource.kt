@file:Suppress("DEPRECATION") // Legacy RxJava and lang methods stay for older extensions.

package eu.kanade.tachiyomi.source

import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import rx.Observable

@Deprecated("Use Source interface directly", ReplaceWith("Source"))
interface CatalogueSource : Source {
    @Deprecated("Use the language API instead", ReplaceWith("language"))
    override val lang: String

    override val language: String
        get() =
            when (lang) {
                "all" -> "mul"
                "other" -> "und"
                else -> lang
            }

    override suspend fun getPopularManga(page: Int): MangasPage = fetchPopularManga(page).awaitSingle()

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage = fetchSearchManga(page, query, filters).awaitSingle()

    override suspend fun getLatestUpdates(page: Int): MangasPage = fetchLatestUpdates(page).awaitSingle()

    @Deprecated("Use the non-RxJava API instead", ReplaceWith("getPopularManga"))
    fun fetchPopularManga(page: Int): Observable<MangasPage> = error(NOT_USED)

    @Deprecated("Use the non-RxJava API instead", ReplaceWith("getSearchManga"))
    fun fetchSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): Observable<MangasPage> = error(NOT_USED)

    @Deprecated("Use the non-RxJava API instead", ReplaceWith("getLatestUpdates"))
    fun fetchLatestUpdates(page: Int): Observable<MangasPage> = error(NOT_USED)
}

private const val NOT_USED = "Not used"
