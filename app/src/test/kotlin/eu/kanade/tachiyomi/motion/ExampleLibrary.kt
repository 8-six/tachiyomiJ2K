package eu.kanade.tachiyomi.motion

import android.app.Application
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.di.DatabaseBindings
import eu.kanade.tachiyomi.source.model.SManga

private const val MINUTE_MILLIS = 60_000L

/** Fills the app's own database with [ExampleWorks], before a screen reads it. */
internal fun seedExampleLibrary(application: Application) {
    val driver =
        AndroidSqliteDriver(
            schema = TachiDatabase.Schema,
            context = application,
            name = DatabaseBindings.DATABASE_NAME,
        )

    driver.use { opened ->
        val database = TachiDatabase(opened)

        database.transaction {
            for (work in ExampleWorks.all.filter(ExampleWork::isFavorite)) database.insert(work)

            database.insertReadings()
        }
    }
}

private fun TachiDatabase.insert(work: ExampleWork) {
    libraryQueries.insertWorkRecord(
        source_id = work.sourceId,
        path = work.path,
        title = work.title,
        kind = work.kind.name,
        favorite = true,
        artist = work.author,
        author = work.author,
        description = work.description,
        status = SManga.ONGOING.toLong(),
        thumbnail_url = work.coverAddress,
        date_added = momentOf(daysAgo = 300L - work.number, hour = 10),
        chapter_flags = 0L,
        viewer_flags = 0L,
        last_update = momentOf(daysAgo = work.lastRelease, hour = 10),
        initialized = true,
        hide_title = false,
        filtered_scanlators = null,
        scanlator_priority = null,
        smart_merge_mode = 0L,
        preferred_tracker = 0L,
        update_strategy = 0L,
        memo = "{}",
        content_type_locked = false,
    )

    val id = idOf(work)

    work.genres.forEachIndexed { index, genre ->
        libraryQueries.insertWorkGenre(work_id = id, position = index.toLong(), name = genre)
    }

    work.category?.let { category -> insertCategory(id = id, name = category, kind = work.kind.name) }

    work.chapterList().forEachIndexed { index, chapter ->
        libraryQueries.insertChapterRecord(
            work_id = id,
            path = chapter.path,
            title = chapter.title,
            source_order = index.toLong(),
            position = 0L,
            read = chapter.number <= work.read,
            bookmarked = false,
            scanlator = null,
            bookmark_color = 0L,
            blacklisted = false,
            date_fetch = chapter.releasedAt,
            date_upload = chapter.releasedAt,
            pages_left = 0L,
            chapter_number = chapter.number.toDouble(),
            memo = "{}",
        )
    }
}

private fun TachiDatabase.insertCategory(
    id: Long,
    name: String,
    kind: String,
) {
    val order = libraryQueries.categories().executeAsList().size

    libraryQueries.insertCategory(
        name = name,
        kind = kind,
        sort_order = order.toLong(),
        flags = 0L,
        manga_sort = null,
        parent_name = null,
        tracker_status = 0L,
        update_interval = 0L,
        date_added = 0L,
        date_modified = 0L,
    )

    val category = libraryQueries.categoryByNameKind(name, kind).executeAsOne()

    libraryQueries.insertWorkCategory(work_id = id, category_id = category.id)
}

// The last chapter read of each work, one work after another over the last days, and a day with three of one work.
private fun TachiDatabase.insertReadings() {
    ExampleWorks.all.filter { work -> work.isFavorite && work.read > 0 }.forEachIndexed { index, work ->
        insertReading(work = work, chapter = work.read, moment = momentOf(daysAgo = index.toLong(), hour = 21))
    }

    for (back in 1..2) {
        val moment = momentOf(daysAgo = 1L, hour = 21) - back * 20 * MINUTE_MILLIS

        insertReading(work = ExampleWorks.bell, chapter = ExampleWorks.bell.read - back, moment = moment)
    }
}

private fun TachiDatabase.insertReading(
    work: ExampleWork,
    chapter: Int,
    moment: Long,
) {
    libraryQueries.insertHistory(
        work_id = idOf(work),
        chapter_path = "/$chapter",
        last_read = moment.coerceAtMost(System.currentTimeMillis() - MINUTE_MILLIS),
        read_duration = 12 * MINUTE_MILLIS,
    )
}

private fun TachiDatabase.idOf(work: ExampleWork): Long =
    libraryQueries.workByKey(source_id = work.sourceId, path = work.path).executeAsOne().id
