package eu.kanade.tachiyomi.data.backup

import android.app.Application
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.core.backup.BackupRestoreReport
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.library.state.LibraryBackupImporter
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

@Inject
@ContributesBinding(AppScope::class)
class ContentResolverBackupImporter(
    private val application: Application,
    private val backup: LibraryBackup,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : LibraryBackupImporter {
    override suspend fun import(uri: String): Result<BackupRestoreReport> =
        try {
            withContext(ioDispatcher) {
                application.contentResolver.openInputStream(uri.toUri()).use { stream ->
                    stream?.let { backup.restoreWithReport(it) }
                        ?: Result.failure(IOException("The file cannot be opened"))
                }
            }
        } catch (e: FileNotFoundException) {
            Result.failure(e)
        } catch (e: SecurityException) {
            Result.failure(IOException("No permission to read the file", e))
        }
}
