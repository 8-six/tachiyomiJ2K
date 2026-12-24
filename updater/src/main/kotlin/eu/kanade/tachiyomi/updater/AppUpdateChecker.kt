package eu.kanade.tachiyomi.updater

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours

/** The fork whose releases update the app, as J2K's `GITHUB_REPO`. */
const val GITHUB_REPO: String = "8-six/tachiyomiJ2K"

/** GitHub's REST API. */
const val GITHUB_API: String = "https://api.github.com"

/**
 * Port of J2K's `AppUpdateChecker`: asks GitHub for the release of [AppUpdateChannel] and tells whether it is newer
 * than the installed build. It only reads; notifying and downloading are up to the caller.
 */
class AppUpdateChecker(
    private val client: OkHttpClient,
    private val apiUrl: String = GITHUB_API,
    private val repo: String = GITHUB_REPO,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    /** Checks [channel] for a build newer than [installed]. Throws [IOException] when GitHub can't be read. */
    suspend fun check(
        installed: InstalledApp,
        channel: AppUpdateChannel,
    ): AppUpdateResult =
        withContext(ioDispatcher) {
            val release =
                when (channel) {
                    AppUpdateChannel.NIGHTLY -> newNightly(installed)
                    AppUpdateChannel.BETA -> newestRelease(installed)
                    AppUpdateChannel.STABLE -> latestRelease(installed)
                }

            release?.let { found -> resultFor(found, installed) } ?: AppUpdateResult.NoNewUpdate
        }

    private suspend fun latestRelease(installed: InstalledApp): GithubRelease? =
        getJson<GithubRelease>("releases/latest")
            ?.takeIf { release -> !release.isNightly && release.isNewerThan(installed.versionName) }

    private suspend fun newestRelease(installed: InstalledApp): GithubRelease? =
        getJson<List<GithubRelease>>("releases")
            .orEmpty()
            .asSequence()
            .take(RECENT_RELEASES)
            // The rolling nightly release doesn't have a version.
            .filter { release -> !release.isNightly && release.isNewerThan(installed.versionName) }
            .reduceOrNull { newest, release -> if (release.isNewerThan(newest.version)) release else newest }

    private suspend fun newNightly(installed: InstalledApp): GithubRelease? {
        val release = getJson<GithubRelease>("releases/tags/${NightlyUpdate.TAG}")
        val commit = release?.nightlyCommit
        val isNewer =
            commit != null &&
                NightlyUpdate.isNewer(
                    releaseCommit = commit,
                    releasePublishedAt = release.publishedAt,
                    installedCommit = installed.commitSha,
                    installedBuildTime = installed.buildTime,
                )

        // The release notes list the latest commits; what this update brings to the installed build reads better.
        return if (isNewer) {
            val changes = changesSince(installedCommit = installed.commitSha, releaseCommit = commit)

            if (changes != null) release.copy(info = changes) else release
        } else {
            null
        }
    }

    // Null when the installed commit is unknown to GitHub (a local build) or GitHub can't tell.
    private suspend fun changesSince(
        installedCommit: String,
        releaseCommit: String,
    ): String? =
        try {
            installedCommit
                .takeIf { commit -> commit.isNotBlank() }
                ?.let { commit -> getJson<GithubCompare>("compare/$commit...$releaseCommit") }
                ?.let { compare -> NightlyUpdate.changesNotes(compare) }
        } catch (e: CancellationException) {
            throw e
        } catch (_: IOException) {
            null
        }

    private fun resultFor(
        release: GithubRelease,
        installed: InstalledApp,
    ): AppUpdateResult? =
        AppUpdateAssets.apkFor(release, installed.abis)?.let { apk ->
            AppUpdateResult.NewUpdate(
                release = release,
                apkUrl = apk.downloadLink,
                checksumsUrl = AppUpdateAssets.checksumsFor(release)?.downloadLink,
                profileUrl = AppUpdateAssets.profileFor(release)?.downloadLink,
            )
        }

    // A 404 means there is nothing there (yet), like a repository without releases.
    private suspend inline fun <reified T> getJson(path: String): T? {
        val request =
            Request
                .Builder()
                .url("$apiUrl/repos/$repo/$path")
                .header(name = "Accept", value = GITHUB_JSON)
                .build()

        return client.newCall(request).await().use { response ->
            when {
                response.code == HTTP_NOT_FOUND -> null
                response.code == HTTP_FORBIDDEN || response.code == HTTP_TOO_MANY -> throw rateLimited(response.code)
                !response.isSuccessful -> throw IOException("GitHub answered HTTP ${response.code}")
                else -> decode<T>(response.body.source().readLimited(MAX_JSON_BYTES))
            }
        }
    }

    private fun rateLimited(code: Int) = AppUpdateRateLimitedException("GitHub answered HTTP $code")

    // A reply that is not what GitHub sends, such as a network's own login page, is a failed check like any other.
    private inline fun <reified T> decode(json: String): T =
        try {
            UpdaterJson.decodeFromString<T>(json)
        } catch (e: SerializationException) {
            throw IOException("GitHub's answer could not be read", e)
        }

    private fun GithubRelease.isNewerThan(version: String): Boolean =
        AppVersion.isNewer(versionTag = this.version, currentVersion = version)

    companion object {
        private const val RECENT_RELEASES = 10
        private const val HTTP_NOT_FOUND = 404
        private const val HTTP_FORBIDDEN = 403
        private const val HTTP_TOO_MANY = 429
        private const val MAX_JSON_BYTES = 4L * 1024 * 1024
        private const val GITHUB_JSON = "application/vnd.github+json"

        /**
         * Whether an automatic check is due: J2K checks nightlies at most hourly, since they change a lot more often
         * than versions do, and other channels at most daily. A check the user asked for is always due.
         */
        fun isDue(
            channel: AppUpdateChannel,
            lastCheckMillis: Long,
            nowMillis: Long,
        ): Boolean {
            val interval: Duration = if (channel == AppUpdateChannel.NIGHTLY) 1.hours else 1.days

            // A clock that was wrong may have left a last check in the future.
            return nowMillis < lastCheckMillis || nowMillis >= lastCheckMillis + interval.inWholeMilliseconds
        }
    }
}
