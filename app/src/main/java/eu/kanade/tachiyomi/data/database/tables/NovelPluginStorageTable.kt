package eu.kanade.tachiyomi.data.database.tables

// 8SIX -->

/** The persistent `@libs/storage` of each LNReader plugin: values are JSON, `expires` is epoch millis or 0. */
object NovelPluginStorageTable {
    const val TABLE = "novel_plugin_storage"

    const val COL_PLUGIN_ID = "plugin_id"

    const val COL_KEY = "key"

    const val COL_VALUE = "value"

    const val COL_EXPIRES = "expires"

    val createTableQuery: String
        get() =
            """CREATE TABLE $TABLE(
            $COL_PLUGIN_ID TEXT NOT NULL,
            $COL_KEY TEXT NOT NULL,
            $COL_VALUE TEXT NOT NULL,
            $COL_EXPIRES INTEGER NOT NULL DEFAULT 0,
            PRIMARY KEY($COL_PLUGIN_ID, $COL_KEY)
            )"""
}
// 8SIX <--
