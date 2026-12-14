package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.network.GET
import eu.kanade.tachiyomi.network.HttpException
import eu.kanade.tachiyomi.network.awaitSuccess
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.flowOn
import okhttp3.CacheControl
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.ResponseBody
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * Downloads extension APKs into [directory], one `<package>.apk` file each.
 *
 * The file name comes from the package name only after it passes [PACKAGE_NAME], so a name such as `../x` cannot
 * leave [directory]. The body goes to a temporary file that is moved into place when it is complete, and it is
 * deleted on every other exit, including cancellation. A body above [maxBytes] fails the download.
 */
class InstallerDownloader(
    private val client: () -> OkHttpClient,
    private val directory: File,
    private val ioDispatcher: CoroutineDispatcher,
    private val maxBytes: Long = DEFAULT_MAX_BYTES,
) {
    /**
     * Progress is conflated: a slow collector sees fewer `Progress` events but always sees the last event. Cancelling
     * the collector cancels the call and interrupts the read.
     */
    fun download(
        pkgName: String,
        url: String,
    ): Flow<InstallerDownloadEvent> =
        channelFlow {
            val target = apkFile(pkgName)

            if (target == null) {
                send(InstallerDownloadEvent.Failed(InstallFailure.InvalidPackageName))
            } else {
                send(fetch(url, target) { trySend(it) })
            }
        }.flowOn(ioDispatcher).buffer(Channel.CONFLATED)

    private fun apkFile(pkgName: String): File? =
        if (PACKAGE_NAME.matches(pkgName)) File(directory, "$pkgName.$APK_EXTENSION") else null

    private suspend fun fetch(
        url: String,
        target: File,
        onProgress: (InstallerDownloadEvent.Progress) -> Unit,
    ): InstallerDownloadEvent =
        try {
            directory.mkdirs()

            val partial = File.createTempFile("download", ".$PARTIAL_EXTENSION", directory)

            try {
                val failure = copyBody(url, partial, onProgress)

                if (failure == null) {
                    Files.move(partial.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING)
                    InstallerDownloadEvent.Done(target)
                } else {
                    InstallerDownloadEvent.Failed(failure)
                }
            } finally {
                // After a move the partial file no longer exists, so this only removes what a failure left.
                partial.delete()
            }
        } catch (e: IOException) {
            InstallerDownloadEvent.Failed(InstallFailure.DownloadFailed(e))
        } catch (e: HttpException) {
            InstallerDownloadEvent.Failed(InstallFailure.DownloadFailed(e))
        } catch (e: IllegalArgumentException) {
            InstallerDownloadEvent.Failed(InstallFailure.DownloadFailed(e))
        }

    private suspend fun copyBody(
        url: String,
        partial: File,
        onProgress: (InstallerDownloadEvent.Progress) -> Unit,
    ): InstallFailure? {
        val call = client().newCall(GET(url, cache = CacheControl.FORCE_NETWORK))
        val response = call.awaitSuccess()

        return response.use { result ->
            val length = result.body.contentLength().takeIf { it >= 0 }

            if (length != null && length > maxBytes) {
                InstallFailure.TooLarge(maxBytes)
            } else {
                copyCancellable(call) {
                    write(body = result.body, partial = partial, totalBytes = length, onProgress = onProgress)
                }
            }
        }
    }

    // A blocked socket read ignores a thread interrupt, so cancelling must also cancel the call.
    private suspend fun copyCancellable(
        call: Call,
        copy: () -> InstallFailure?,
    ): InstallFailure? =
        coroutineScope {
            val copying = async(ioDispatcher) { copy() }

            try {
                copying.await()
            } finally {
                if (!copying.isCompleted) call.cancel()
            }
        }

    private fun write(
        body: ResponseBody,
        partial: File,
        totalBytes: Long?,
        onProgress: (InstallerDownloadEvent.Progress) -> Unit,
    ): InstallFailure? {
        val buffer = ByteArray(BUFFER_BYTES)
        var written = 0L
        var reported = 0L

        body.source().use { source ->
            partial.outputStream().use { output ->
                var count = source.read(buffer)

                while (count >= 0 && written <= maxBytes) {
                    output.write(buffer, 0, count)
                    written += count

                    if (written - reported >= PROGRESS_STEP_BYTES) {
                        reported = written
                        onProgress(InstallerDownloadEvent.Progress(downloadedBytes = written, totalBytes = totalBytes))
                    }

                    count = source.read(buffer)
                }
            }
        }

        return if (written > maxBytes) InstallFailure.TooLarge(maxBytes) else null
    }

    companion object {
        const val DEFAULT_MAX_BYTES = 200L * 1024 * 1024

        const val APK_EXTENSION = "apk"
        const val PARTIAL_EXTENSION = "part"

        private const val BUFFER_BYTES = 8 * 1024
        private const val PROGRESS_STEP_BYTES = 64 * 1024L

        // Every segment starts with a letter, so the name has no slash, no `..` and no empty segment.
        private val PACKAGE_NAME = Regex("[A-Za-z][A-Za-z0-9_]*(\\.[A-Za-z][A-Za-z0-9_]*)+")
    }
}
