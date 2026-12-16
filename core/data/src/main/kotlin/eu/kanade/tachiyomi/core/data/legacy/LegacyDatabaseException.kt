package eu.kanade.tachiyomi.core.data.legacy

@Suppress("MissingStackTraceRecoverable") // The public error field is part of the importer contract for A7.
class LegacyDatabaseException(
    val error: LegacyImportError,
    cause: Throwable? = null,
) : Exception(error.message, cause)
