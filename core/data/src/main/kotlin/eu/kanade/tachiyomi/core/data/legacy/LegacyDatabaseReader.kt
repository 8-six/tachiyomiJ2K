package eu.kanade.tachiyomi.core.data.legacy

import java.io.Closeable

interface LegacyDatabaseReader : Closeable {
    fun userVersion(): Int

    fun tables(): List<String>

    fun columns(table: String): List<String>

    fun query(sql: String): List<LegacyRow>
}
