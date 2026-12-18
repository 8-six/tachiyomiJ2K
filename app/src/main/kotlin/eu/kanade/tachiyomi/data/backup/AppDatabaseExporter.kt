package eu.kanade.tachiyomi.data.backup

import android.app.Application
import androidx.core.net.toUri
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import dev.zacsweers.metro.SingleIn
import eu.kanade.tachiyomi.core.data.DatabaseExport
import eu.kanade.tachiyomi.di.ApplicationScope
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.settings.state.SettingsDatabaseExporter
import eu.kanade.tachiyomi.feature.settings.state.SettingsExportStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.FileNotFoundException
import java.io.IOException
import java.io.OutputStream

/** J2K's Export database: copies the library database to a document in the application scope. */
@SingleIn(AppScope::class)
@Inject
@ContributesBinding(AppScope::class)
class AppDatabaseExporter(
    private val application: Application,
    private val databaseExport: DatabaseExport,
    @param:ApplicationScope private val scope: CoroutineScope,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : SettingsDatabaseExporter {
    private val mutableStatus = MutableStateFlow<SettingsExportStatus>(SettingsExportStatus.Idle)

    override val status: StateFlow<SettingsExportStatus> = mutableStatus.asStateFlow()

    override fun fileName(): String = DatabaseExport.fileName()

    // DatabaseExport.export closes the stream it gets.
    @Suppress("MissingUseCall")
    override fun export(uri: String) {
        val current = mutableStatus.value

        if (current == SettingsExportStatus.Exporting ||
            !mutableStatus.compareAndSet(expect = current, update = SettingsExportStatus.Exporting)
        ) {
            return
        }

        scope.launch(ioDispatcher) {
            val result =
                openOutput(uri).fold(
                    onSuccess = { output -> databaseExport.export(output) },
                    onFailure = { error -> Result.failure(error) },
                )

            mutableStatus.value =
                result.fold(
                    onSuccess = { SettingsExportStatus.Exported },
                    onFailure = { error -> SettingsExportStatus.Failed(error.message ?: error.javaClass.simpleName) },
                )
        }
    }

    override fun clearResult() {
        mutableStatus.update { current ->
            if (current == SettingsExportStatus.Exporting) current else SettingsExportStatus.Idle
        }
    }

    private fun openOutput(uri: String): Result<OutputStream> =
        try {
            application.contentResolver.openOutputStream(uri.toUri(), "wt")?.let { stream -> Result.success(stream) }
                ?: Result.failure(IOException("The file cannot be opened"))
        } catch (error: FileNotFoundException) {
            Result.failure(error)
        } catch (error: SecurityException) {
            Result.failure(IOException("No permission to use the file", error))
        }
}
