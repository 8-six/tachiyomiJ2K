package eu.kanade.tachiyomi.data.backup

import android.app.Application
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.backup.Backup
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupRunner
import eu.kanade.tachiyomi.feature.settings.state.SettingsBackupStatus
import eu.kanade.tachiyomi.feature.settings.state.SettingsRestoreCheck
import eu.kanade.tachiyomi.feature.settings.state.isRunning
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.FileNotFoundException
import java.io.IOException

/**
 * Runs manual backups and restores in the application scope, so leaving the page does not stop them, with J2K's
 * progress and result notifications. One job at a time, as J2K's job checks did.
 */
@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
class AppBackupRunner(
    private val application: Application,
    private val backup: LibraryBackup,
    private val notifier: BackupNotifier,
    private val checker: BackupRestoreChecker,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsBackupRunner {
    private val mutableStatus = MutableStateFlow<SettingsBackupStatus>(SettingsBackupStatus.Idle)

    override val status: StateFlow<SettingsBackupStatus> = mutableStatus.asStateFlow()

    override fun fileName(): String = Backup.getBackupFilename()

    // LibraryBackup.write closes the stream it gets.
    @Suppress("MissingUseCall")
    override fun create(
        uri: String,
        flags: Int,
    ) {
        run(isRestore = false) {
            val written =
                openFile { application.contentResolver.openOutputStream(uri.toUri(), "wt") }
                    .mapCatching { output -> backup.write(output, flags).getOrThrow() }

            written.fold(
                onSuccess = {
                    notifier.showResult(title = application.getString(R.string.backup_created), text = null)
                    SettingsBackupStatus.Created
                },
                onFailure = { error -> failed(isRestore = false, error = error) },
            )
        }
    }

    // LibraryBackup.inspect closes the stream it gets.
    @Suppress("MissingUseCall")
    override suspend fun check(uri: String): SettingsRestoreCheck =
        withContext(ioDispatcher) {
            openFile { application.contentResolver.openInputStream(uri.toUri()) }
                .mapCatching { input -> backup.inspect(input).getOrThrow() }
                .fold(
                    onSuccess = { contents ->
                        if (contents.workCount == 0) {
                            SettingsRestoreCheck.Empty
                        } else {
                            SettingsRestoreCheck.Ready(checker.check(contents))
                        }
                    },
                    onFailure = { error -> SettingsRestoreCheck.Invalid(error.message.orEmpty()) },
                )
        }

    // LibraryBackup.restoreWithReport closes the stream it gets.
    @Suppress("MissingUseCall")
    override fun restore(
        uri: String,
        flags: Int,
    ) {
        run(isRestore = true) {
            val throttle = RestoreProgressThrottle()
            val restored =
                openFile { application.contentResolver.openInputStream(uri.toUri()) }
                    .mapCatching { input ->
                        val result =
                            backup.restoreWithReport(input = input, flags = flags) { done, total, title ->
                                if (throttle.shouldShow(done = done, total = total)) {
                                    notifier.showRestoreProgress(done = done, total = total, title = title)
                                }
                            }

                        result.getOrThrow()
                    }

            restored.fold(
                onSuccess = { report ->
                    notifier.showResult(
                        title = application.getString(R.string.restore_completed),
                        text =
                            application.resources.getQuantityString(
                                R.plurals.restore_completed_message,
                                report.restoredWorks,
                                report.restoredWorks,
                                report.ignored.size,
                            ),
                    )
                    SettingsBackupStatus.Restored(report)
                },
                onFailure = { error -> failed(isRestore = true, error = error) },
            )
        }
    }

    override fun clearResult() {
        mutableStatus.update { current -> if (current.isRunning) current else SettingsBackupStatus.Idle }
    }

    private fun run(
        isRestore: Boolean,
        job: suspend () -> SettingsBackupStatus,
    ) {
        val running = if (isRestore) SettingsBackupStatus.Restoring else SettingsBackupStatus.Creating
        val current = mutableStatus.value

        if (current.isRunning || !mutableStatus.compareAndSet(expect = current, update = running)) return

        notifier.showProgress(isRestore)
        scope.launch(ioDispatcher) { mutableStatus.value = job() }
    }

    private fun failed(
        isRestore: Boolean,
        error: Throwable,
    ): SettingsBackupStatus {
        val title = application.getString(if (isRestore) R.string.restore_error else R.string.backup_failed)

        notifier.showResult(title = title, text = error.message)

        return SettingsBackupStatus.Failed(isRestore = isRestore, message = error.message.orEmpty())
    }

    private inline fun <T : Any> openFile(open: () -> T?): Result<T> =
        try {
            open()?.let { stream -> Result.success(stream) }
                ?: Result.failure(IOException("The file cannot be opened"))
        } catch (error: FileNotFoundException) {
            Result.failure(error)
        } catch (error: SecurityException) {
            Result.failure(IOException("No permission to use the file", error))
        }
}
