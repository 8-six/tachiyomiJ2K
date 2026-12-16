package eu.kanade.tachiyomi.data.legacy

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseException
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseReader
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import eu.kanade.tachiyomi.core.data.legacy.LegacyRow
import eu.kanade.tachiyomi.core.data.legacy.LegacyValue
import java.io.File

@Suppress("TooGenericExceptionCaught") // Android SQLite calls throw runtime wrappers that map to typed import errors.
internal class AndroidLegacyDatabaseReader(
    private val database: SQLiteDatabase,
    private val tempDirectory: File? = null,
) : LegacyDatabaseReader {
    override fun userVersion(): Int =
        mapErrors {
            database.rawQuery("PRAGMA user_version", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0) else 0
            }
        }

    override fun tables(): List<String> =
        mapErrors {
            database
                .rawQuery("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name", null)
                .use { cursor ->
                    buildList {
                        while (cursor.moveToNext()) {
                            add(cursor.getString(0))
                        }
                    }
                }
        }

    override fun columns(table: String): List<String> =
        mapErrors {
            database.rawQuery("PRAGMA table_info(${quoteIdentifier(table)})", null).use { cursor ->
                val nameIndex = cursor.getColumnIndexOrThrow("name")

                buildList {
                    while (cursor.moveToNext()) {
                        add(cursor.getString(nameIndex))
                    }
                }
            }
        }

    override fun query(sql: String): List<LegacyRow> =
        mapErrors {
            database.rawQuery(sql, null).use { cursor ->
                val columnNames = cursor.columnNames
                val rows = mutableListOf<LegacyRow>()

                while (cursor.moveToNext()) {
                    val values = linkedMapOf<String, LegacyValue>()

                    for (index in columnNames.indices) {
                        values[columnNames[index]] = readValue(cursor = cursor, index = index)
                    }

                    rows += LegacyRow(values)
                }

                rows
            }
        }

    override fun close() {
        try {
            database.close()
        } catch (error: RuntimeException) {
            throw mapLegacySqliteException(error)
        } finally {
            tempDirectory?.deleteRecursively()
        }
    }

    private fun <T> mapErrors(block: () -> T): T =
        try {
            block()
        } catch (error: RuntimeException) {
            throw mapLegacySqliteException(error)
        }

    private fun readValue(
        cursor: Cursor,
        index: Int,
    ): LegacyValue =
        when (cursor.getType(index)) {
            Cursor.FIELD_TYPE_NULL -> LegacyValue.Null
            Cursor.FIELD_TYPE_INTEGER -> LegacyValue.IntegerValue(cursor.getLong(index))
            Cursor.FIELD_TYPE_FLOAT -> LegacyValue.RealValue(cursor.getDouble(index))
            Cursor.FIELD_TYPE_STRING -> LegacyValue.TextValue(cursor.getString(index))
            Cursor.FIELD_TYPE_BLOB -> LegacyValue.Blob
            else -> throw LegacyDatabaseException(LegacyImportError.InvalidData("unsupported SQLite column type"))
        }

    private companion object {
        fun quoteIdentifier(name: String): String {
            val quote = '"'.toString()
            val escaped = name.replace(oldValue = quote, newValue = quote + quote)

            return quote + escaped + quote
        }
    }
}
