package eu.kanade.tachiyomi.core.data.legacy

sealed interface LegacyImportError {
    val message: String

    data object Locked : LegacyImportError {
        override val message: String
            get() = "tachiyomi.db is locked. Close TachiyomiJ2K and try again."
    }

    data object Corrupt : LegacyImportError {
        override val message: String
            get() = "tachiyomi.db is damaged or is not a SQLite database."
    }

    data class UnsupportedVersion(
        val version: Int,
    ) : LegacyImportError {
        override val message: String
            get() = "tachiyomi.db has unsupported schema version $version. Supported versions are 29 and 30."
    }

    data class MissingSchema(
        val missing: List<String>,
    ) : LegacyImportError {
        override val message: String
            get() = "tachiyomi.db is missing required tables or columns: ${missing.joinToString()}."
    }

    data class Io(
        val reason: String,
    ) : LegacyImportError {
        override val message: String
            get() = "Could not access the database: $reason"
    }

    data class InvalidData(
        val reason: String,
    ) : LegacyImportError {
        override val message: String
            get() = "tachiyomi.db has invalid data: $reason"
    }
}
