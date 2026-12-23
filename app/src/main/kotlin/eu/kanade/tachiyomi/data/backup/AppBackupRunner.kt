package eu.kanade.tachiyomi.data.backup

import android.app.Application
import android.os.SystemClock
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.core.backup.Backup
import eu.kanade.tachiyomi.core.backup.LibraryBackup
import eu.kanade.tachiyomi.core.data.RestoreProgressListener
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
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Runs manual backups and restores in the application scope, so leaving the page does not stop them, with J2K's
 * progress and result notifications. One job at a time, as J2K's job checks did.
 */
@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
@Suppress("LongParameterList") // Each step of a job is a collaborator of its own; a holder class would add nothing.
class AppBackupRunner(
    private val application: Application,
    private val backup: LibraryBackup,
    private val notifier: BackupNotifier,
    private val checker: BackupRestoreChecker,
    private val errorLog: RestoreErrorLog,
    private val followUp: RestoreFollowUp,
    private val miuiWarning: MiuiBackupWarning,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsBackupRunner {
    private val mutableStatus = MutableStateFlow<SettingsBackupStatus>(SettingsBackupStatus.Idle)

    // Set by Stop and read between works, never a job cancel: a restore already saved must still report its result.
    private val isStopRequested = AtomicBoolean(false)

    override val status: StateFlow<SettingsBackupStatus> = mutableStatus.asStateFlow()

    override fun fileName(): String = Backup.getBackupFilename()

    // LibraryBackup.write closes the stream it gets.
    @Suppress("MissingUseCall")
    override fun create(
        uri: String,
        flags: Int,
    ) {
        miuiWarning.showIfNeeded()
        run(isRestore = false) {
            val written =
                openFile { application.contentResolver.openOutputStream(uri.toUri(), "wt") }
                    .mapCatching { output -> backup.write(output, flags).getOrThrow() }

            written.fold(
                onSuccess = {
                    notifier.showBackupCreated(uri.toUri())
                    SettingsBackupStatus.Created
                },
                onFailure = { error -> failed(isRestore = false, error = error) },
            )
        }
    }

    // LibraryBackup.inspect closes the stream it gets.
    @Suppress("MissingUseCall")
    override suspend fun check(uri: String): SettingsRestoreCheck {
        miuiWarning.showIfNeeded()

        return withContext(ioDispatcher) {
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
    }

    override fun restore(
        uri: String,
        flags: Int,
    ) {
        run(isRestore = true) {
            try {
                restoreFrom(uri = uri, flags = flags)
            } catch (_: RestoreStoppedException) {
                notifier.showResult(title = application.getString(R.string.restore_stopped), text = null)
                SettingsBackupStatus.Idle
            }
        }
    }

    /** J2K's Stop action. Nothing of the backup is kept; a restore that is already saved finishes instead. */
    fun stopRestore() {
        isStopRequested.set(true)
    }

    // LibraryBackup.restoreWithReport closes the stream it gets.
    @Suppress("MissingUseCall")
    private suspend fun restoreFrom(
        uri: String,
        flags: Int,
    ): SettingsBackupStatus {
        val startedAt = SystemClock.elapsedRealtime()
        val throttle = RestoreProgressThrottle()
        val progress =
            RestoreProgressListener { done, total, title ->
                if (isStopRequested.get()) throw RestoreStoppedException()

                if (throttle.shouldShow(done = done, total = total)) {
                    notifier.showRestoreProgress(done = done, total = total, title = title)
                }
            }

        val input = openFile { application.contentResolver.openInputStream(uri.toUri()) }
        val restored =
            input.fold(
                onSuccess = { stream -> backup.restoreWithReport(input = stream, flags = flags, progress = progress) },
                onFailure = { error -> Result.failure(error) },
            )

        return restored.fold(
            onSuccess = { report ->
                followUp.schedule(flags)
                notifier.showRestoreCompleted(
                    report = report,
                    elapsedMillis = SystemClock.elapsedRealtime() - startedAt,
                    logUri = errorLog.write(report.ignored),
                )
                SettingsBackupStatus.Restored(report)
            },
            onFailure = { error -> failed(isRestore = true, error = error) },
        )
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

        isStopRequested.set(false)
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
