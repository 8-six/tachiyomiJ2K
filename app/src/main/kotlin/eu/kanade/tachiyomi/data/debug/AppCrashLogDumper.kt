package eu.kanade.tachiyomi.data.debug

import android.app.Application
import android.util.Log
import androidx.core.content.FileProvider
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.extension.ExtensionManager
import eu.kanade.tachiyomi.feature.settings.state.CrashLogDumper
import eu.kanade.tachiyomi.feature.settings.state.DebugInfoReader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * J2K's CrashLogUtil: the build and device facts, the installed extensions and the error lines of logcat, in
 * `tachiyomi_crash_logs.txt` under the cache, shared through the app's FileProvider. Every logcat line goes through
 * [LogRedactor] first, so no token or password leaves with the file.
 */
@Inject
@ContributesBinding(AppScope::class)
class AppCrashLogDumper(
    private val application: Application,
    private val debugInfo: DebugInfoReader,
    private val extensions: ExtensionManager,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : CrashLogDumper {
    override suspend fun dump(): String? {
        val header =
            crashLogHeader(
                appId = application.packageName,
                versionCode = BuildConfig.VERSION_CODE.toLong(),
                info = debugInfo.read(),
                extensions = extensions.installed.value,
            )

        return withContext(ioDispatcher) {
            try {
                val file = writeLog(header)

                FileProvider.getUriForFile(application, "${application.packageName}.$PROVIDER_SUFFIX", file).toString()
            } catch (error: IOException) {
                Log.w(TAG, "Cannot write the crash log", error)
                null
            } catch (error: SecurityException) {
                Log.w(TAG, "Cannot read logcat", error)
                null
            }
        }
    }

    private fun writeLog(header: String): File {
        val folder = File(application.cacheDir, LOG_FOLDER).apply { mkdirs() }
        val file = File(folder, LOG_FILE)
        // J2K's filter: errors of every tag, the whole buffer, then exit.
        val process = ProcessBuilder("logcat", "-d", "*:E").redirectErrorStream(true).start()

        file.bufferedWriter().use { writer ->
            writer.appendLine(header)
            writer.appendLine()
            process.inputStream.bufferedReader().useLines { lines ->
                lines.forEach { line -> writer.appendLine(LogRedactor.redact(line)) }
            }
        }

        // logcat -d exits once the buffer is out; the wait only reaps it, and a stuck one is not left behind.
        if (!process.waitFor(LOGCAT_TIMEOUT_SECONDS, TimeUnit.SECONDS)) process.destroy()

        return file
    }

    private companion object {
        const val TAG = "CrashLog"
        const val LOG_FOLDER = "logs"
        const val LOG_FILE = "tachiyomi_crash_logs.txt"
        const val PROVIDER_SUFFIX = "files"
        const val LOGCAT_TIMEOUT_SECONDS = 5L
    }
}
