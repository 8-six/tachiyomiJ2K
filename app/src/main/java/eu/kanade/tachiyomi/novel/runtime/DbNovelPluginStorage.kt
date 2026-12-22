package eu.kanade.tachiyomi.novel.runtime

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import eu.kanade.tachiyomi.data.database.tables.NovelPluginStorageTable.COL_EXPIRES
import eu.kanade.tachiyomi.data.database.tables.NovelPluginStorageTable.COL_KEY
import eu.kanade.tachiyomi.data.database.tables.NovelPluginStorageTable.COL_PLUGIN_ID
import eu.kanade.tachiyomi.data.database.tables.NovelPluginStorageTable.COL_VALUE
import eu.kanade.tachiyomi.data.database.tables.NovelPluginStorageTable.TABLE

// 8SIX -->

/** [NovelPluginStorage] in the app database (`novel_plugin_storage`), so plugin logins and caches survive restarts. */
class DbNovelPluginStorage(
    private val openHelper: SupportSQLiteOpenHelper,
) : NovelPluginStorage {
    override fun get(
        pluginId: String,
        key: String,
    ): String? =
        openHelper.readableDatabase
            .query("SELECT $COL_VALUE FROM $TABLE WHERE $COL_PLUGIN_ID = ? AND $COL_KEY = ?", arrayOf(pluginId, key))
            .use { if (it.moveToFirst()) it.getString(0) else null }

    override fun set(
        pluginId: String,
        key: String,
        value: String,
        expires: Long,
    ) {
        val values =
            ContentValues(4).apply {
                put(COL_PLUGIN_ID, pluginId)
                put(COL_KEY, key)
                put(COL_VALUE, value)
                put(COL_EXPIRES, expires)
            }
        openHelper.writableDatabase.insert(TABLE, SQLiteDatabase.CONFLICT_REPLACE, values)
    }

    override fun delete(
        pluginId: String,
        key: String,
    ) {
        openHelper.writableDatabase.delete(TABLE, "$COL_PLUGIN_ID = ? AND $COL_KEY = ?", arrayOf(pluginId, key))
    }

    override fun keys(pluginId: String): List<String> =
        openHelper.readableDatabase
            .query("SELECT $COL_KEY FROM $TABLE WHERE $COL_PLUGIN_ID = ? ORDER BY $COL_KEY", arrayOf(pluginId))
            .use { cursor -> buildList { while (cursor.moveToNext()) add(cursor.getString(0)) } }
            .filterNot(NovelPluginStorage::isReserved)

    override fun clear(pluginId: String) {
        openHelper.writableDatabase.delete(TABLE, "$COL_PLUGIN_ID = ?", arrayOf(pluginId))
    }

    /** Drops expired items of every plugin. The runtime also drops an expired item when a plugin reads it. */
    fun deleteExpired(now: Long = System.currentTimeMillis()) {
        openHelper.writableDatabase.delete(TABLE, "$COL_EXPIRES > 0 AND $COL_EXPIRES < ?", arrayOf(now))
    }
}
// 8SIX <--
