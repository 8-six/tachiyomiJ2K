package eu.kanade.tachiyomi.data.debug

import android.app.Application
import android.os.Build
import android.webkit.WebView
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.ContributesBinding
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.BuildConfig
import eu.kanade.tachiyomi.di.DatabaseBindings
import eu.kanade.tachiyomi.di.IoDispatcher
import eu.kanade.tachiyomi.feature.more.state.formatBuildTime
import eu.kanade.tachiyomi.feature.settings.state.DebugInfo
import eu.kanade.tachiyomi.feature.settings.state.DebugInfoReader
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext

/** J2K's DebugController facts: this build, the WebView, the library database file and the device. */
@Inject
@ContributesBinding(AppScope::class)
class AppDebugInfoReader(
    private val application: Application,
    @param:IoDispatcher private val ioDispatcher: CoroutineDispatcher,
) : DebugInfoReader {
    override suspend fun read(): DebugInfo =
        withContext(ioDispatcher) {
            val database = application.getDatabasePath(DatabaseBindings.DATABASE_NAME)
            val oneUiVersion = DeviceVersions.oneUiVersion
            // J2K's DebugController shows the MIUI row only when the OneUI row is absent.
            val miuiVersion = if (oneUiVersion == null) DeviceVersions.miuiVersion else null

            DebugInfo(
                versionName = BuildConfig.VERSION_NAME,
                buildType = BuildConfig.BUILD_TYPE,
                commitSha = BuildConfig.COMMIT_SHA,
                buildTime = formatBuildTime(BuildConfig.BUILD_TIME),
                webView = webViewVersion(),
                abis = Build.SUPPORTED_ABIS.toList(),
                databaseBytes = database.takeIf { file -> file.exists() }?.length(),
                model = "${Build.MANUFACTURER} ${Build.MODEL} (${Build.DEVICE})",
                androidVersion = "${androidRelease()} (${Build.DISPLAY})",
                oneUiVersion = oneUiVersion,
                miuiVersion = miuiVersion,
            )
        }

    private fun webViewVersion(): String? =
        WebView.getCurrentWebViewPackage()?.let { webView ->
            val label = webView.applicationInfo?.loadLabel(application.packageManager) ?: webView.packageName

            listOfNotNull(label, webView.versionName).joinToString(" ")
        }

    // A preview build names its codename, as J2K shows it.
    private fun androidRelease(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Build.VERSION.RELEASE_OR_PREVIEW_DISPLAY
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Build.VERSION.RELEASE_OR_CODENAME
        } else {
            Build.VERSION.RELEASE
        }
}
