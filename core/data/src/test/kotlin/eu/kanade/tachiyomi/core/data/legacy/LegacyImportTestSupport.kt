package eu.kanade.tachiyomi.core.data.legacy

import eu.kanade.tachiyomi.core.data.LibraryRepository
import eu.kanade.tachiyomi.core.data.LibraryState
import eu.kanade.tachiyomi.core.data.WorkMetadata
import eu.kanade.tachiyomi.core.data.WorkRecord
import eu.kanade.tachiyomi.core.database.TachiDatabase
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.Work
import eu.kanade.tachiyomi.core.domain.WorkKey
import kotlinx.coroutines.test.TestDispatcher
import java.nio.file.Files
import java.nio.file.Path
import java.security.MessageDigest

internal fun sha256(file: Path): String =
    MessageDigest
        .getInstance("SHA-256")
        .digest(Files.readAllBytes(file))
        .joinToString("") { byte -> "%02x".format(byte) }

internal fun directoryEntries(directory: Path): List<String> =
    Files.list(directory).use { stream ->
        stream
            .map { path -> path.fileName.toString() }
            .sorted()
            .toList()
    }

internal suspend fun seedTarget(library: LibraryRepository) {
    val key = WorkKey(sourceId = 99L, path = "/existing")

    library.restore(
        LibraryState(
            works =
                listOf(
                    WorkRecord(
                        work = Work(key = key, title = "Existing", kind = MediaKind.MANGA, isFavorite = true),
                        metadata = WorkMetadata(author = "Local"),
                    ),
                ),
        ),
    )
}

internal fun legacyImport(
    file: Path,
    database: TachiDatabase,
    dispatcher: TestDispatcher,
    isImmutable: Boolean = true,
): LegacyDatabaseImport =
    LegacyDatabaseImport(
        source = JdbcLegacyDatabaseSource(file = file, isImmutable = isImmutable),
        library = LibraryRepository(database, dispatcher),
        ioDispatcher = dispatcher,
    )
