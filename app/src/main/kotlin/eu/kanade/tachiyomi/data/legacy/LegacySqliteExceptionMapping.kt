package eu.kanade.tachiyomi.data.legacy

import android.database.sqlite.SQLiteCantOpenDatabaseException
import android.database.sqlite.SQLiteDatabaseCorruptException
import android.database.sqlite.SQLiteDatabaseLockedException
import android.database.sqlite.SQLiteException
import eu.kanade.tachiyomi.core.data.legacy.LegacyDatabaseException
import eu.kanade.tachiyomi.core.data.legacy.LegacyImportError
import java.io.IOException

internal fun mapLegacySqliteException(error: Throwable): LegacyDatabaseException {
    if (error is LegacyDatabaseException) return error

    val message = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
    val lower = message.lowercase()
    val mapped =
        when (error) {
            is SQLiteDatabaseLockedException -> LegacyImportError.Locked
            is SQLiteDatabaseCorruptException -> LegacyImportError.Corrupt
            is SQLiteCantOpenDatabaseException -> LegacyImportError.Io(message)
            is SQLiteException -> mapSqliteException(lower = lower, message = message)
            is IOException -> LegacyImportError.Io(message)
            is SecurityException -> LegacyImportError.Io("permission denied")
            else -> LegacyImportError.Io(message)
        }

    return LegacyDatabaseException(mapped, error)
}

private fun mapSqliteException(
    lower: String,
    message: String,
): LegacyImportError =
    when {
        "locked" in lower || "busy" in lower -> {
            LegacyImportError.Locked
        }

        "malformed" in lower || "not a database" in lower || "corrupt" in lower -> {
            LegacyImportError.Corrupt
        }

        "no such table:" in lower || "no such column:" in lower -> {
            LegacyImportError.MissingSchema(listOf(missingSchemaName(message)))
        }

        else -> {
            LegacyImportError.Io(message)
        }
    }

private val MISSING_SCHEMA = Regex("""no such (?:table|column): ([^)\s]+)""")

private fun missingSchemaName(message: String): String {
    val match = MISSING_SCHEMA.find(message)

    return if (match == null) message else match.groupValues[1]
}
