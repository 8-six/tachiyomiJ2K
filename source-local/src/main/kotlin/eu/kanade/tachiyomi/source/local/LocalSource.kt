@file:Suppress(
    "DEPRECATION",
    "MissingUseCall",
    "OVERRIDE_DEPRECATION",
) // The extension ABI keeps CatalogueSource, lang, genre and Page(index, url) deprecated but required.

package eu.kanade.tachiyomi.source.local

import eu.kanade.tachiyomi.source.CatalogueSource
import eu.kanade.tachiyomi.source.UnmeteredSource
import eu.kanade.tachiyomi.source.model.Filter
import eu.kanade.tachiyomi.source.model.FilterList
import eu.kanade.tachiyomi.source.model.MangasPage
import eu.kanade.tachiyomi.source.model.Page
import eu.kanade.tachiyomi.source.model.SChapter
import eu.kanade.tachiyomi.source.model.SManga
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream
import java.util.concurrent.TimeUnit

private const val ORDER_TITLE = 0
private const val ORDER_DATE = 1
private val LATEST_THRESHOLD_MS = TimeUnit.DAYS.toMillis(7)

/**
 * The library the user keeps in folders: one folder per title, holding cover.jpg, details.json and chapters as
 * folders, ZIP, CBZ or EPUB files. Blocking file work runs on [ioDispatcher].
 *
 * A missing, corrupt or unreadable file never throws: the item is skipped or left without the data that failed.
 * [clock] is in epoch milliseconds. [novelOverride] is described at [LocalChapters].
 */
@Suppress("TooManyFunctions") // The Source API and the J2K local source API are one class.
class LocalSource(
    private val roots: LocalRoots,
    private val ioDispatcher: CoroutineDispatcher,
    private val strings: LocalSourceStrings = LocalSourceStrings(),
    private val clock: () -> Long = System::currentTimeMillis,
    novelOverride: (SManga) -> Boolean? = { null },
) : CatalogueSource,
    UnmeteredSource {
    private val chapters = LocalChapters(roots, strings, novelOverride)
    private val covers = LocalCovers(roots)
    private val details = LocalDetails(roots)

    override val id = ID

    override val name: String
        get() = strings.sourceName

    override val lang = "other"

    override val supportsLatest = true

    override fun getFilterList() = FilterList(OrderBy(strings, Filter.Sort.Selection(ORDER_TITLE, ascending = true)))

    override suspend fun getPopularManga(page: Int): MangasPage = browse("", POPULAR_ORDER, since = null)

    override suspend fun getLatestUpdates(page: Int): MangasPage =
        browse("", LATEST_ORDER, since = clock() - LATEST_THRESHOLD_MS)

    override suspend fun getSearchManga(
        page: Int,
        query: String,
        filters: FilterList,
    ): MangasPage =
        browse(query, filters.filterIsInstance<OrderBy>().firstOrNull()?.state ?: POPULAR_ORDER, since = null)

    /** The title with the fields of its details file. A details file that cannot be read leaves [manga] as it is. */
    override suspend fun getMangaDetails(manga: SManga): SManga {
        val json = withContext(ioDispatcher) { details.read(manga.url) } ?: return manga
        val copy = manga.copy()

        copy.title = json.title ?: manga.title
        copy.author = json.author ?: manga.author
        copy.artist = json.artist ?: manga.artist
        copy.description = json.description ?: manga.description
        copy.status = json.status ?: manga.status

        if (json.genre != null) {
            copy.genre = json.genre.joinToString(", ")
            copy.genres = json.genre
        }

        return copy
    }

    override suspend fun getChapterList(manga: SManga): List<SChapter> =
        withContext(ioDispatcher) { chapters.list(manga) }

    /** Image names of the chapter as page urls. Empty when the chapter file is missing or unreadable. */
    override suspend fun getPageList(chapter: SChapter): List<Page> =
        withContext(ioDispatcher) {
            openPages(chapter)?.use { pages -> pages.names.mapIndexed { index, name -> Page(index, name) } }.orEmpty()
        }

    /** The pages of the chapter, to read with [ChapterPages.open]. The caller closes them. */
    fun openPages(chapter: SChapter): ChapterPages? = resolve(chapter)?.run { format.openPages() }

    /** The file of the chapter, and the section of an EPUB novel chapter. Null when the file is gone. */
    fun resolve(chapter: SChapter): LocalChapterRef? = roots.resolveChapter(chapter.url)

    /**
     * Whether [manga] is read as a novel, its chapters being the sections of its EPUB books, as [getChapterList]
     * decides. Reads the files, so it runs off the main thread.
     */
    fun isNovel(manga: SManga): Boolean = chapters.isNovel(manga)

    /**
     * Whether every chapter file of [manga] is an EPUB, the titles J2K lets the user read as a book or as a comic.
     * Reads the folder, so it runs off the main thread.
     */
    fun isEpub(manga: SManga): Boolean =
        chapters.files(manga).let { files ->
            files.isNotEmpty() && files.all { file -> LocalFormat.detect(file) is LocalFormat.Epub }
        }

    fun getMangaLang(manga: SManga): String = details.language(manga.url)

    /** Saves [manga] to the details file of its folder. False when the folder does not exist or is not writable. */
    fun updateMangaInfo(
        manga: SManga,
        lang: String?,
    ): Boolean = details.write(manga, lang)

    /** Replaces the cover of [manga] with [input] and points the manga at it. Null when it cannot be saved. */
    fun updateCover(
        manga: SManga,
        input: InputStream,
    ): File? = covers.write(manga.url, input)?.also { manga.thumbnail_url = it.absolutePath }

    private suspend fun browse(
        query: String,
        order: Filter.Sort.Selection,
        since: Long?,
    ): MangasPage =
        withContext(ioDispatcher) {
            val matching =
                roots.titleDirectories().filter {
                    if (since == null) it.name.contains(query, ignoreCase = true) else it.lastModified >= since
                }

            // The name is unique only after the filter: a later root can hold the recent copy of a title.
            val folders = matching.distinctBy { it.name }

            val mangas =
                sorted(folders, order).map { folder ->
                    ensureActive()
                    toManga(folder)
                }

            MangasPage(mangas, false)
        }

    private fun sorted(
        folders: List<LocalFile>,
        order: Filter.Sort.Selection,
    ): List<LocalFile> {
        val ascending =
            when (order.index) {
                ORDER_TITLE -> folders.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
                ORDER_DATE -> folders.sortedBy { it.lastModified }
                else -> return folders
            }

        return if (order.ascending) ascending else ascending.asReversed()
    }

    private fun toManga(folder: LocalFile): SManga {
        val manga =
            SManga.create().apply {
                title = folder.name
                url = folder.name
                thumbnail_url = covers.find(folder.name)?.location
            }

        val files = chapters.files(manga)

        // The chapter list is only needed to find the oldest chapter, for its book details and its cover.
        if (manga.thumbnail_url == null || files.any { LocalFormat.detect(it) is LocalFormat.Epub }) {
            fillFromOldestChapter(manga, files)
        }

        return manga
    }

    private fun fillFromOldestChapter(
        manga: SManga,
        files: List<LocalFile>,
    ) {
        val chapterList = chapters.list(manga, files)
        val oldest = chapterList.lastOrNull() ?: return
        val format = resolve(oldest)?.format

        if (format is LocalFormat.Epub) {
            val book = "${manga.url}/${format.file.name}"

            fillFromBook(
                manga,
                format.file,
                singleBook = chapterList.all { it.url == book || it.url.startsWith("$book$SECTION_SEPARATOR") },
            )
        }

        if (manga.thumbnail_url == null && format != null) {
            manga.thumbnail_url = covers.extract(format, manga.url)?.absolutePath
        }
    }

    private fun fillFromBook(
        manga: SManga,
        file: LocalFile,
        singleBook: Boolean,
    ) {
        val meta = file.asDiskFile()?.let { EpubBook.open(it) }?.use { it.metadata } ?: return

        manga.author = meta.authors.takeIf { it.isNotEmpty() }?.joinToString(", ")
        manga.description = meta.description

        if (singleBook) {
            meta.title?.let { manga.title = it }
        }
    }

    companion object {
        const val ID = 0L

        private val POPULAR_ORDER = Filter.Sort.Selection(ORDER_TITLE, ascending = true)
        private val LATEST_ORDER = Filter.Sort.Selection(ORDER_DATE, ascending = false)
    }
}
