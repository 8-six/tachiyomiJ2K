package eu.kanade.tachiyomi.feature.manga.state

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import eu.kanade.tachiyomi.core.data.CategoryRepository
import eu.kanade.tachiyomi.core.data.ChapterRepository
import eu.kanade.tachiyomi.core.data.LibraryEditingRepository
import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.update.SourceChapterSync
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.core.preferences.PreferenceDefaults
import eu.kanade.tachiyomi.core.preferences.Preferences
import eu.kanade.tachiyomi.domain.catalog.CatalogWebIssue
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle

/** One stored work in an in-memory database, with fakes for what the app binds, to build [EntryViewModel] on. */
@OptIn(ExperimentalCoroutinesApi::class)
internal class EntryFixture(
    private val scope: TestScope,
    driver: JdbcSqliteDriver,
    sourceId: Long,
) {
    val key = WorkKey(sourceId = sourceId, path = "/blue")
    val database = TachiDatabase(driver)
    val queries = database.libraryQueries
    val dispatcher = StandardTestDispatcher(scope.testScheduler)
    val accents = CoverAccents()
    val preferences =
        Preferences(store = FakePreferenceStore(), defaults = PreferenceDefaults(isDynamicColorAvailable = false))
    val editing = LibraryEditingRepository(database = database, ioDispatcher = dispatcher)
    val library = LibraryRepository(database, dispatcher)
    val chapters = ChapterRepository(database = database, ioDispatcher = dispatcher)
    val downloads = FakeEntryDownloads()
    val links = FakeEntryLinks()
    val tracking = FakeTrackProgressSync()
    val source = FakeUpdateSource()
    val files = mutableMapOf<String, CoverFile>()
    val epub = FakeEntryEpubExport()
    val metadata = FakeEntryMetadata()
    val reloadedCovers = mutableListOf<EntryCover>()
    var isCoverReloaded = true
    var isLocalEpub = false

    /** What the app would classify a refresh failure as. */
    var webIssue: CatalogWebIssue? = null

    private val workId: Long

    init {
        queries.insertWork(
            source_id = key.sourceId,
            path = key.path,
            title = "Blue Period",
            kind = MediaKind.MANGA.name,
            favorite = true,
            artist = null,
            author = "Tsubasa Yamaguchi",
            description = null,
            status = 1L,
            thumbnail_url = "cover://blue",
            date_added = 0L,
            chapter_flags = 0L,
            viewer_flags = 0L,
        )
        workId = queries.workByKey(source_id = key.sourceId, path = key.path).executeAsOne().id
    }

    /** Marks the work as fetched once, so opening it does not refresh from the source. */
    fun markInitialized(
        artist: String? = null,
        description: String? = null,
    ) {
        queries.updateWorkFromSource(
            title = "Blue Period",
            artist = artist,
            author = "Tsubasa Yamaguchi",
            description = description,
            status = 1L,
            thumbnail_url = "cover://blue",
            update_strategy = 0L,
            id = workId,
        )
    }

    fun insertGenre(name: String) {
        queries.insertWorkGenre(work_id = workId, position = 0L, name = name)
    }

    fun insertCategory(
        name: String,
        order: Long,
    ) {
        queries.insertCategory(
            name = name,
            kind = MediaKind.MANGA.name,
            sort_order = order,
            flags = 0L,
            manga_sort = null,
            parent_name = null,
            tracker_status = 0L,
            update_interval = 0L,
            date_added = 0L,
            date_modified = 0L,
        )
    }

    fun categoryId(name: String): Long =
        queries
            .categories()
            .executeAsList()
            .first { it.name == name }
            .id

    fun categoryNames(): List<String> = queries.categoriesByWork(workId).executeAsList().map { it.name }

    fun insertChapter(chapter: StoredChapter) {
        queries.insertChapterRecord(
            work_id = workId,
            path = chapter.path,
            title = chapter.title,
            source_order = chapter.sourceOrder,
            position = chapter.position,
            read = chapter.isRead,
            bookmarked = chapter.isBookmarked,
            scanlator = chapter.scanlator,
            bookmark_color = 0L,
            blacklisted = false,
            date_fetch = 0L,
            date_upload = chapter.dateUpload,
            pages_left = 0L,
            chapter_number = chapter.number,
            memo = "{}",
        )
    }

    fun viewModel(
        preview: EntryPreview? = null,
        buildDispatcher: CoroutineDispatcher? = null,
    ): EntryViewModel {
        val viewModel =
            EntryViewModel(
                key = key,
                library = library,
                editing = editing,
                coverReader = { uri -> files.getValue(uri) },
                services =
                    EntryServices(
                        chapters = chapters,
                        categories = CategoryRepository(database = database, ioDispatcher = dispatcher),
                        preferences = preferences,
                        downloads = downloads,
                        links = links,
                        refresher =
                            EntryRefresher(
                                source = source,
                                chapterSync = SourceChapterSync(database = database, ioDispatcher = dispatcher),
                                webIssues = { webIssue },
                            ),
                        tracking = tracking,
                        epub = epub,
                        localFiles = { isLocalEpub },
                        metadata = metadata,
                        pictures = { cover ->
                            reloadedCovers += cover
                            isCoverReloaded
                        },
                    ),
                preview = preview,
                defaultDispatcher = buildDispatcher ?: dispatcher,
                accents = accents,
            )

        scope.advanceUntilIdle()

        return viewModel
    }
}

internal suspend fun withFixture(
    scope: TestScope,
    sourceId: Long = 1L,
    block: suspend EntryFixture.() -> Unit,
) {
    JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY, schema = TachiDatabase.Schema).use { driver ->
        EntryFixture(scope = scope, driver = driver, sourceId = sourceId).block()
    }
}
