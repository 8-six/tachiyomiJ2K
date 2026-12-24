package eu.kanade.tachiyomi.updater

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/**
 * Downloads the APK of an update, as J2K's `AppDownloadInstallJob.downloadApk`, and verifies it against the release's
 * `SHA256SUMS` before handing it over to the installer.
 */
class AppUpdateDownloader(
    private val client: OkHttpClient,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /**
     * Downloads [update] to [target] and returns it. [onProgress] gets the percent done whenever it grows. A release
     * with `SHA256SUMS` must list the file with the same hash, or this throws [AppUpdateVerificationException] and
     * leaves nothing at [target]; a release without one (J2K's) is left to the installer's signature check.
     */
    suspend fun download(
        update: AppUpdateResult.NewUpdate,
        target: File,
        onProgress: (Int) -> Unit = {},
    ): File =
        fetchVerified(
            url = update.apkUrl,
            checksumsUrl = update.checksumsUrl,
            target = target,
            onProgress = onProgress,
        )

    /**
     * Downloads the compile profile of [update] to [target], verified as the APK is. False, with nothing at [target],
     * when the release has none or it can't be had: the update installs without it.
     */
    suspend fun downloadProfile(
        update: AppUpdateResult.NewUpdate,
        target: File,
    ): Boolean {
        withContext(ioDispatcher) { target.delete() }
        val url = update.profileUrl ?: return false

        return try {
            fetchVerified(url = url, checksumsUrl = update.checksumsUrl, target = target)
            true
        } catch (_: IOException) {
            false
        }
    }

    private suspend fun fetchVerified(
        url: String,
        checksumsUrl: String?,
        target: File,
        onProgress: (Int) -> Unit = {},
    ): File =
        withContext(ioDispatcher) {
            val fileName = url.substringAfterLast('/')
            val expected = checksumsUrl?.let { sums -> expectedHash(checksumsUrl = sums, fileName = fileName) }
            val partial = File(target.parentFile, "${target.name}.part")

            try {
                val actual = fetch(url = url, file = partial, onProgress = onProgress)

                if (expected != null && expected != actual) {
                    throw AppUpdateVerificationException("$fileName doesn't match its SHA-256 in the release")
                }

                target.delete()

                if (!partial.renameTo(target)) throw IOException("Couldn't move the update to $target")
                target
            } finally {
                partial.delete()
            }
        }

    private suspend fun expectedHash(
        checksumsUrl: String,
        fileName: String,
    ): String {
        val text =
            client.newCall(get(checksumsUrl)).await().use { response ->
                checkSuccess(response)
                response.body.source().readLimited(MAX_CHECKSUMS_BYTES)
            }

        return Sha256Sums.parse(text)[fileName]
            ?: throw AppUpdateVerificationException("$fileName is not in the release's SHA256SUMS")
    }

    // Returns the SHA-256 of what it wrote, in lower-case hex.
    private suspend fun fetch(
        url: String,
        file: File,
        onProgress: (Int) -> Unit,
    ): String =
        client.newCall(get(url)).await().use { response ->
            checkSuccess(response)
            val body = response.body
            val length = body.contentLength()

            requireWithinLimit(length)
            var reported = -1

            body.byteStream().use { input ->
                copyHashing(input = input, file = file) { written ->
                    requireWithinLimit(written)
                    val percent = if (length > 0) (written * PERCENT / length).toInt() else 0

                    if (percent > reported) {
                        reported = percent
                        onProgress(percent)
                    }
                }
            }
        }

    private suspend fun copyHashing(
        input: InputStream,
        file: File,
        onWritten: (Long) -> Unit,
    ): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val chunk = ByteArray(CHUNK_BYTES)
        var total = 0L

        file.outputStream().use { output ->
            var read = input.read(chunk)

            while (read != -1) {
                currentCoroutineContext().ensureActive()
                total += read
                onWritten(total)
                digest.update(chunk, 0, read)
                output.write(chunk, 0, read)
                read = input.read(chunk)
            }
        }

        return digest.digest().joinToString(separator = "") { byte -> "%02x".format(byte) }
    }

    private fun checkSuccess(response: Response) {
        if (!response.isSuccessful) throw IOException("The update server answered HTTP ${response.code}")
    }

    private fun requireWithinLimit(bytes: Long) {
        if (bytes > MAX_APK_BYTES) throw IOException("The update is larger than $MAX_APK_BYTES bytes")
    }

    private fun get(url: String): Request =
        Request
            .Builder()
            .url(url)
            .cacheControl(CacheControl.FORCE_NETWORK)
            .build()

    private companion object {
        const val MAX_CHECKSUMS_BYTES = 64L * 1024
        const val MAX_APK_BYTES = 256L * 1024 * 1024
        const val CHUNK_BYTES = 64 * 1024
        const val PERCENT = 100
    }
}
