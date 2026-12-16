package eu.kanade.tachiyomi.core.data.legacy

internal object LegacySchemaValidator {
    data class Info(
        val version: Int,
        val hasSearchMetadata: Boolean,
        val tables: List<String>,
    )

    private const val VERSION_29 = 29
    private const val VERSION_30 = 30
    private const val SEARCH_METADATA = "search_metadata"
    private const val ID = "_id"
    private const val MANGA_ID = "manga_id"

    private val MANGA_V29_COLUMNS =
        listOf(
            ID,
            "source",
            "url",
            "artist",
            "author",
            "description",
            "genre",
            "title",
            "status",
            "thumbnail_url",
            "favorite",
            "last_update",
            "initialized",
            "viewer",
            "hideTitle",
            "chapter_flags",
            "date_added",
            "filtered_scanlators",
            "scanlator_priority",
            "smart_merge_mode",
            "preferred_tracker",
            "update_strategy",
            "memo",
        )
    private val MANGA_V30_COLUMNS = MANGA_V29_COLUMNS + listOf("content_type", "content_type_locked")

    private val CHAPTER_COLUMNS =
        listOf(
            ID,
            MANGA_ID,
            "url",
            "name",
            "scanlator",
            "read",
            "bookmark",
            "last_page_read",
            "pages_left",
            "chapter_number",
            "source_order",
            "date_fetch",
            "date_upload",
            "memo",
            "bookmark_color",
            "blacklisted",
        )

    private val CATEGORY_V29_COLUMNS =
        listOf(
            ID,
            "name",
            "sort",
            "flags",
            "manga_order",
            "parent_id",
            "tracker_status",
            "update_interval",
            "update_last_run",
            "date_added",
            "date_modified",
        )
    private val CATEGORY_V30_COLUMNS = CATEGORY_V29_COLUMNS + "content_type"

    private val MANGA_CATEGORY_COLUMNS = listOf(ID, MANGA_ID, "category_id")

    private val HISTORY_COLUMNS =
        listOf("history_id", "history_chapter_id", "history_last_read", "history_time_read")

    private val TRACK_COLUMNS =
        listOf(
            ID,
            MANGA_ID,
            "sync_id",
            "remote_id",
            "library_id",
            "title",
            "last_chapter_read",
            "total_chapters",
            "status",
            "score",
            "remote_url",
            "start_date",
            "finish_date",
            "private",
        )

    private val MERGED_MANGA_COLUMNS =
        listOf(ID, "merge_id", MANGA_ID, "priority", "is_info_manga", "get_chapter_updates")

    private val HIGHLIGHT_COLUMNS =
        listOf(
            ID,
            MANGA_ID,
            "chapter_id",
            "start_offset",
            "end_offset",
            "text",
            "color",
            "note",
            "date_created",
        )

    private val NOVEL_PLUGIN_STORAGE_COLUMNS = listOf("plugin_id", "key", "value", "expires")

    private val SEARCH_METADATA_COLUMNS =
        listOf(MANGA_ID, "uploader", "extra", "indexed_extra", "extra_version")

    fun validate(reader: LegacyDatabaseReader): Info {
        val version = reader.userVersion()

        if (version != VERSION_29 && version != VERSION_30) {
            throw LegacyDatabaseException(LegacyImportError.UnsupportedVersion(version))
        }

        val tables = reader.tables()
        val tableNames = tables.map { it.lowercase() }.toSet()
        val missing = mutableListOf<String>()

        for ((table, columns) in expectedSchema(version)) {
            if (table.lowercase() !in tableNames) {
                missing += table
            } else {
                checkColumns(reader = reader, table = table, expected = columns, missing = missing)
            }
        }

        val hasSearchMetadata = SEARCH_METADATA in tableNames

        if (hasSearchMetadata) {
            checkColumns(
                reader = reader,
                table = SEARCH_METADATA,
                expected = SEARCH_METADATA_COLUMNS,
                missing = missing,
            )
        }

        if (missing.isNotEmpty()) {
            throw LegacyDatabaseException(LegacyImportError.MissingSchema(missing))
        }

        return Info(version = version, hasSearchMetadata = hasSearchMetadata, tables = tables)
    }

    private fun checkColumns(
        reader: LegacyDatabaseReader,
        table: String,
        expected: List<String>,
        missing: MutableList<String>,
    ) {
        val actual = reader.columns(table).map { it.lowercase() }.toSet()

        for (column in expected) {
            if (column.lowercase() !in actual) {
                missing += "$table.$column"
            }
        }
    }

    private fun expectedSchema(version: Int): Map<String, List<String>> {
        val schema =
            linkedMapOf(
                "mangas" to if (version == VERSION_30) MANGA_V30_COLUMNS else MANGA_V29_COLUMNS,
                "chapters" to CHAPTER_COLUMNS,
                "categories" to if (version == VERSION_30) CATEGORY_V30_COLUMNS else CATEGORY_V29_COLUMNS,
                "mangas_categories" to MANGA_CATEGORY_COLUMNS,
                "history" to HISTORY_COLUMNS,
                "manga_sync" to TRACK_COLUMNS,
                "merged_manga" to MERGED_MANGA_COLUMNS,
            )

        if (version == VERSION_30) {
            schema["highlights"] = HIGHLIGHT_COLUMNS
            schema["novel_plugin_storage"] = NOVEL_PLUGIN_STORAGE_COLUMNS
        }

        return schema
    }
}
