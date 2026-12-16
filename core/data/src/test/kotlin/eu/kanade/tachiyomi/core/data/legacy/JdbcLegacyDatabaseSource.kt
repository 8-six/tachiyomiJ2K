package eu.kanade.tachiyomi.core.data.legacy

import java.nio.file.Files
import java.nio.file.Path
import java.sql.DriverManager
import java.sql.SQLException

internal class JdbcLegacyDatabaseSource(
    private val file: Path,
    private val isImmutable: Boolean = true,
) : LegacyDatabaseSource {
    override fun openReadOnly(): LegacyDatabaseReader? {
        if (!Files.exists(file)) return null

        return try {
            val connection = DriverManager.getConnection(readOnlyUrl())

            JdbcLegacyDatabaseReader(connection)
        } catch (error: SQLException) {
            throw mapJdbcSqlException(error)
        }
    }

    private fun readOnlyUrl(): String {
        val base = "jdbc:sqlite:file:${file.toAbsolutePath()}?mode=ro"

        return if (isImmutable) "$base&immutable=1" else "$base&busy_timeout=0"
    }
}

internal fun mapJdbcSqlException(error: SQLException): LegacyDatabaseException {
    val message = error.message?.takeIf { it.isNotBlank() } ?: error.javaClass.simpleName
    val lower = message.lowercase()
    val mapped =
        when {
            "locked" in lower || "busy" in lower -> {
                LegacyImportError.Locked
            }

            "not a database" in lower || "malformed" in lower || "corrupt" in lower -> {
                LegacyImportError.Corrupt
            }

            "no such table:" in lower || "no such column:" in lower -> {
                LegacyImportError.MissingSchema(listOf(missingName(message)))
            }

            else -> {
                LegacyImportError.Io(message)
            }
        }

    return LegacyDatabaseException(mapped, error)
}

private val MISSING_NAME = Regex("""no such (?:table|column): ([^)\s]+)""")

private fun missingName(message: String): String {
    val match = MISSING_NAME.find(message)

    return if (match == null) message else match.groupValues[1]
}
