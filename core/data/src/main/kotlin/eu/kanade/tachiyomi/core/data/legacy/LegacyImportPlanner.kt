package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.RestoreIssue

internal class LegacyImportPlanner {
    fun plan(reader: LegacyDatabaseReader): LegacyImportPlan {
        val schema = LegacySchemaValidator.validate(reader)
        val ignored = mutableListOf<RestoreIssue>()
        val categoryCatalog =
            mapLegacyCategories(
                rows = reader.readRows(table = "categories"),
                version = schema.version,
                ignored = ignored,
            )
        val accumulator =
            LegacyImportAccumulator(
                version = schema.version,
                ignored = ignored,
                categories = categoryCatalog.categories,
                categoryKeysByLegacyId = categoryCatalog.keysByLegacyId,
            )

        accumulator.limitations += LegacyImportLimitation.CUSTOM_INFO_AND_COVERS
        mapLegacyWorks(
            rows = reader.readRows(table = "mangas"),
            version = schema.version,
            accumulator = accumulator,
        )
        mapLegacyChapters(
            rows = reader.readRows(table = "chapters"),
            accumulator = accumulator,
        )
        mapLegacyMemberships(
            rows = reader.readRows(table = "mangas_categories"),
            accumulator = accumulator,
        )
        mapLegacyCategoryOrders(catalog = categoryCatalog, accumulator = accumulator)
        mapLegacyHistory(
            rows = reader.readRows(table = "history", orderBy = "history_id"),
            accumulator = accumulator,
        )
        mapLegacyTracking(
            rows = reader.readRows(table = "manga_sync"),
            accumulator = accumulator,
        )
        mapLegacyMergedMembers(
            rows = reader.readRows(table = "merged_manga"),
            accumulator = accumulator,
        )
        mapOptionalTables(reader = reader, schema = schema, accumulator = accumulator)
        reportUnknownTables(reader = reader, schema = schema, accumulator = accumulator)

        return accumulator.buildPlan()
    }

    private fun mapOptionalTables(
        reader: LegacyDatabaseReader,
        schema: LegacySchemaValidator.Info,
        accumulator: LegacyImportAccumulator,
    ) {
        if (schema.version >= VERSION_30) {
            mapLegacyHighlights(
                rows = reader.readRows(table = "highlights"),
                accumulator = accumulator,
            )
            accumulator.omittedPluginStorageEntries =
                countRows(reader = reader, table = "novel_plugin_storage")
            accumulator.limitations += LegacyImportLimitation.NOVEL_PLUGIN_STORAGE
            reportOmittedPluginStorage(accumulator = accumulator)
        }

        if (schema.hasSearchMetadata) {
            mapLegacySearchMetadata(
                rows = reader.readRows(table = "search_metadata", orderBy = "manga_id"),
                accumulator = accumulator,
            )
        }
    }

    private fun reportOmittedPluginStorage(accumulator: LegacyImportAccumulator) {
        val omitted = accumulator.omittedPluginStorageEntries

        if (omitted > 0) {
            accumulator.issue(
                location = "table novel_plugin_storage",
                reason = "$omitted novel plugin storage entries omitted",
            )
        }
    }

    private fun reportUnknownTables(
        reader: LegacyDatabaseReader,
        schema: LegacySchemaValidator.Info,
        accumulator: LegacyImportAccumulator,
    ) {
        val known =
            if (schema.version >= VERSION_30) {
                KNOWN_TABLES + "highlights" + "novel_plugin_storage"
            } else {
                KNOWN_TABLES
            }

        for (table in schema.tables) {
            val lower = table.lowercase()

            if (lower in known || lower == "android_metadata" || lower.startsWith("sqlite_")) continue

            val count = countRows(reader = reader, table = table)

            accumulator.issue(
                location = "table $table",
                reason = "unsupported legacy table ($count rows)",
            )
        }
    }

    private fun LegacyDatabaseReader.readRows(
        table: String,
        orderBy: String = "_id",
    ): List<LegacyRow> = query("SELECT * FROM $table ORDER BY $orderBy").map { row -> row.withTable(table) }

    private fun countRows(
        reader: LegacyDatabaseReader,
        table: String,
    ): Int {
        val sql = "SELECT COUNT(*) AS count FROM ${quoteIdentifier(table)}"
        val row = reader.query(sql).single().withTable(table)

        return row.requireInt("count")
    }

    private fun quoteIdentifier(name: String): String {
        val quote = '"'.toString()
        val escaped = name.replace(oldValue = quote, newValue = quote + quote)

        return quote + escaped + quote
    }

    private companion object {
        const val VERSION_30 = 30

        val KNOWN_TABLES =
            setOf(
                "mangas",
                "chapters",
                "categories",
                "mangas_categories",
                "history",
                "manga_sync",
                "merged_manga",
                "search_metadata",
            )
    }
}
