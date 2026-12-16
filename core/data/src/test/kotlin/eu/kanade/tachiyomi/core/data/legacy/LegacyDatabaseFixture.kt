package eu.kanade.tachiyomi.core.data.legacy

import java.nio.file.Files
import java.nio.file.Path
import java.sql.Connection
import java.sql.DriverManager
import java.sql.PreparedStatement
import java.sql.Types

internal class LegacyDatabaseFixture private constructor(
    private val connection: Connection,
) : AutoCloseable {
    fun insert(
        table: String,
        vararg values: Pair<String, Any?>,
    ) {
        val columns = values.joinToString(", ") { (name, _) -> quoteIdentifier(name) }
        val placeholders = values.joinToString(", ") { "?" }
        val sql = "INSERT INTO ${quoteIdentifier(table)} ($columns) VALUES ($placeholders)"

        connection.prepareStatement(sql).use { statement ->
            values.forEachIndexed { index, (_, value) ->
                bindValue(statement = statement, index = index + 1, value = value)
            }

            statement.executeUpdate()
        }
    }

    fun execute(sql: String) {
        connection.createStatement().use { statement ->
            statement.executeUpdate(sql)
        }
    }

    fun createSearchMetadata() {
        execute(SEARCH_METADATA_DDL)
    }

    fun createUnknownTable(
        name: String,
        rows: List<String>,
    ) {
        execute("CREATE TABLE $name (id INTEGER, value TEXT)")

        for ((index, value) in rows.withIndex()) {
            insert(name, "id" to index + 1L, "value" to value)
        }
    }

    override fun close() {
        connection.close()
    }

    private fun bindValue(
        statement: PreparedStatement,
        index: Int,
        value: Any?,
    ) {
        when (value) {
            null -> statement.setNull(index, Types.NULL)
            is ByteArray -> statement.setBytes(index, value)
            is Boolean -> statement.setInt(index, if (value) 1 else 0)
            else -> statement.setObject(index, value)
        }
    }

    companion object {
        private const val MANGA_DDL =
            "CREATE TABLE mangas (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "source INTEGER NOT NULL DEFAULT 0," +
                "url TEXT NOT NULL DEFAULT ''," +
                "artist TEXT," +
                "author TEXT," +
                "description TEXT," +
                "genre TEXT," +
                "title TEXT NOT NULL DEFAULT ''," +
                "status INTEGER NOT NULL DEFAULT 0," +
                "thumbnail_url TEXT," +
                "favorite INTEGER NOT NULL DEFAULT 0," +
                "last_update INTEGER," +
                "initialized INTEGER NOT NULL DEFAULT 0," +
                "viewer INTEGER NOT NULL DEFAULT 0," +
                "hideTitle INTEGER NOT NULL DEFAULT 0," +
                "chapter_flags INTEGER NOT NULL DEFAULT 0," +
                "date_added INTEGER," +
                "filtered_scanlators TEXT," +
                "scanlator_priority TEXT," +
                "smart_merge_mode INTEGER NOT NULL DEFAULT 0," +
                "preferred_tracker INTEGER NOT NULL DEFAULT 0," +
                "update_strategy INTEGER NOT NULL DEFAULT 0," +
                "memo TEXT NOT NULL DEFAULT '{}'"
        private const val MANGA_V30_SUFFIX =
            ", content_type INTEGER NOT NULL DEFAULT 0," +
                "content_type_locked INTEGER NOT NULL DEFAULT 0)"
        private const val DDL_END = ")"

        private const val CHAPTER_DDL =
            "CREATE TABLE chapters (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "manga_id INTEGER NOT NULL DEFAULT 0," +
                "url TEXT NOT NULL DEFAULT ''," +
                "name TEXT NOT NULL DEFAULT ''," +
                "scanlator TEXT," +
                "read INTEGER NOT NULL DEFAULT 0," +
                "bookmark INTEGER NOT NULL DEFAULT 0," +
                "last_page_read INTEGER NOT NULL DEFAULT 0," +
                "pages_left INTEGER NOT NULL DEFAULT 0," +
                "chapter_number REAL NOT NULL DEFAULT -1," +
                "source_order INTEGER NOT NULL DEFAULT 0," +
                "date_fetch INTEGER NOT NULL DEFAULT 0," +
                "date_upload INTEGER NOT NULL DEFAULT 0," +
                "memo TEXT NOT NULL DEFAULT '{}'," +
                "bookmark_color INTEGER NOT NULL DEFAULT 0," +
                "blacklisted INTEGER NOT NULL DEFAULT 0)"

        private const val CATEGORY_DDL =
            "CREATE TABLE categories (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "name TEXT NOT NULL DEFAULT ''," +
                "sort INTEGER NOT NULL DEFAULT 0," +
                "flags INTEGER NOT NULL DEFAULT 0," +
                "manga_order TEXT NOT NULL DEFAULT ''," +
                "parent_id INTEGER NOT NULL DEFAULT 0," +
                "tracker_status INTEGER NOT NULL DEFAULT 0," +
                "update_interval INTEGER NOT NULL DEFAULT 0," +
                "update_last_run INTEGER NOT NULL DEFAULT 0," +
                "date_added INTEGER NOT NULL DEFAULT 0," +
                "date_modified INTEGER NOT NULL DEFAULT 0"
        private const val CATEGORY_V30_SUFFIX = ", content_type INTEGER NOT NULL DEFAULT 0)"

        private const val MANGA_CATEGORY_DDL =
            "CREATE TABLE mangas_categories (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "manga_id INTEGER NOT NULL DEFAULT 0," +
                "category_id INTEGER NOT NULL DEFAULT 0)"

        private const val HISTORY_DDL =
            "CREATE TABLE history (" +
                "history_id INTEGER NOT NULL PRIMARY KEY," +
                "history_chapter_id INTEGER NOT NULL DEFAULT 0," +
                "history_last_read INTEGER," +
                "history_time_read INTEGER)"

        private const val TRACK_DDL =
            "CREATE TABLE manga_sync (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "manga_id INTEGER NOT NULL DEFAULT 0," +
                "sync_id INTEGER NOT NULL DEFAULT 0," +
                "remote_id INTEGER NOT NULL DEFAULT 0," +
                "library_id INTEGER," +
                "title TEXT NOT NULL DEFAULT ''," +
                "last_chapter_read REAL NOT NULL DEFAULT 0," +
                "total_chapters INTEGER NOT NULL DEFAULT 0," +
                "status INTEGER NOT NULL DEFAULT 0," +
                "score REAL NOT NULL DEFAULT 0," +
                "remote_url TEXT NOT NULL DEFAULT ''," +
                "start_date INTEGER NOT NULL DEFAULT 0," +
                "finish_date INTEGER NOT NULL DEFAULT 0," +
                "private INTEGER NOT NULL DEFAULT 0)"

        private const val MERGED_MANGA_DDL =
            "CREATE TABLE merged_manga (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "merge_id INTEGER NOT NULL DEFAULT 0," +
                "manga_id INTEGER NOT NULL DEFAULT 0," +
                "priority INTEGER NOT NULL DEFAULT 0," +
                "is_info_manga INTEGER NOT NULL DEFAULT 0," +
                "get_chapter_updates INTEGER NOT NULL DEFAULT 1)"

        private const val HIGHLIGHT_DDL =
            "CREATE TABLE highlights (" +
                "_id INTEGER NOT NULL PRIMARY KEY," +
                "manga_id INTEGER NOT NULL DEFAULT 0," +
                "chapter_id INTEGER NOT NULL DEFAULT 0," +
                "start_offset INTEGER NOT NULL DEFAULT 0," +
                "end_offset INTEGER NOT NULL DEFAULT 0," +
                "text TEXT NOT NULL DEFAULT ''," +
                "color INTEGER NOT NULL DEFAULT 0," +
                "note TEXT," +
                "date_created INTEGER NOT NULL DEFAULT 0)"

        private const val NOVEL_PLUGIN_STORAGE_DDL =
            "CREATE TABLE novel_plugin_storage (" +
                "plugin_id TEXT NOT NULL," +
                "key TEXT NOT NULL," +
                "value TEXT NOT NULL," +
                "expires INTEGER NOT NULL DEFAULT 0," +
                "PRIMARY KEY(plugin_id, key))"

        private const val SEARCH_METADATA_DDL =
            "CREATE TABLE search_metadata (" +
                "manga_id INTEGER NOT NULL," +
                "uploader TEXT," +
                "extra TEXT NOT NULL DEFAULT ''," +
                "indexed_extra TEXT," +
                "extra_version INTEGER NOT NULL DEFAULT 0)"

        fun create(
            file: Path,
            version: Int,
        ): LegacyDatabaseFixture {
            Files.deleteIfExists(file)
            val connection = DriverManager.getConnection("jdbc:sqlite:${file.toAbsolutePath()}")
            val fixture = LegacyDatabaseFixture(connection)

            fixture.createSchema(version)
            fixture.execute("PRAGMA user_version = $version")

            return fixture
        }

        private fun LegacyDatabaseFixture.createSchema(version: Int) {
            for (ddl in baseSchema(version)) {
                execute(ddl)
            }
        }

        private fun baseSchema(version: Int): List<String> {
            val schema =
                mutableListOf(
                    MANGA_DDL + if (version >= 30) MANGA_V30_SUFFIX else DDL_END,
                    CHAPTER_DDL,
                    CATEGORY_DDL + if (version >= 30) CATEGORY_V30_SUFFIX else DDL_END,
                    MANGA_CATEGORY_DDL,
                    HISTORY_DDL,
                    TRACK_DDL,
                    MERGED_MANGA_DDL,
                )

            if (version >= 30) {
                schema += HIGHLIGHT_DDL
                schema += NOVEL_PLUGIN_STORAGE_DDL
            }

            return schema
        }

        private fun quoteIdentifier(name: String): String {
            val quote = '"'.toString()
            val escaped = name.replace(oldValue = quote, newValue = quote + quote)

            return quote + escaped + quote
        }
    }
}
