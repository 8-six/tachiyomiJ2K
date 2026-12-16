package eu.kanade.tachiyomi.core.data.legacy

import java.sql.Connection
import java.sql.ResultSet
import java.sql.SQLException

internal class JdbcLegacyDatabaseReader(
    private val connection: Connection,
) : LegacyDatabaseReader {
    override fun userVersion(): Int =
        mapErrors {
            connection.createStatement().use { statement ->
                statement.executeQuery("PRAGMA user_version").use { result ->
                    if (result.next()) result.getInt(1) else 0
                }
            }
        }

    override fun tables(): List<String> =
        mapErrors {
            connection.createStatement().use { statement ->
                statement
                    .executeQuery("SELECT name FROM sqlite_master WHERE type = 'table' ORDER BY name")
                    .use(::readStrings)
            }
        }

    override fun columns(table: String): List<String> =
        mapErrors {
            connection.createStatement().use { statement ->
                statement.executeQuery("PRAGMA table_info(${quoteIdentifier(table)})").use { result ->
                    buildList {
                        while (result.next()) {
                            add(result.getString("name"))
                        }
                    }
                }
            }
        }

    override fun query(sql: String): List<LegacyRow> =
        mapErrors {
            connection.createStatement().use { statement ->
                statement.executeQuery(sql).use(::readRows)
            }
        }

    override fun close() {
        try {
            connection.close()
        } catch (error: SQLException) {
            throw mapJdbcSqlException(error)
        }
    }

    private fun <T> mapErrors(block: () -> T): T =
        try {
            block()
        } catch (error: SQLException) {
            throw mapJdbcSqlException(error)
        }

    private fun readRows(result: ResultSet): List<LegacyRow> {
        val metadata = result.metaData
        val names = List(metadata.columnCount) { index -> metadata.getColumnLabel(index + 1) }
        val rows = mutableListOf<LegacyRow>()

        while (result.next()) {
            val values = linkedMapOf<String, LegacyValue>()

            for (index in names.indices) {
                values[names[index]] = readValue(result, index + 1)
            }

            rows += LegacyRow(values)
        }

        return rows
    }

    private fun readStrings(result: ResultSet): List<String> =
        buildList {
            while (result.next()) {
                add(result.getString(1))
            }
        }

    private fun readValue(
        result: ResultSet,
        index: Int,
    ): LegacyValue =
        when (val value = result.getObject(index)) {
            null -> {
                LegacyValue.Null
            }

            is Int, is Long, is Short, is Byte -> {
                LegacyValue.IntegerValue((value as Number).toLong())
            }

            is Float, is Double -> {
                LegacyValue.RealValue((value as Number).toDouble())
            }

            is String -> {
                LegacyValue.TextValue(value)
            }

            is ByteArray -> {
                LegacyValue.Blob
            }

            is Boolean -> {
                LegacyValue.IntegerValue(if (value) 1L else 0L)
            }

            else -> {
                throw LegacyDatabaseException(
                    LegacyImportError.InvalidData("unsupported SQLite value ${value.javaClass.simpleName}"),
                )
            }
        }

    private companion object {
        fun quoteIdentifier(name: String): String {
            val quote = '"'.toString()
            val escaped = name.replace(oldValue = quote, newValue = quote + quote)

            return quote + escaped + quote
        }
    }
}
