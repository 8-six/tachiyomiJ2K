package eu.kanade.tachiyomi.data.debug

import eu.kanade.tachiyomi.extension.LoadedExtension
import eu.kanade.tachiyomi.feature.settings.state.DebugInfo

/**
 * J2K's `getDebugInfo` and extension list at the top of a crash log, in English as it goes to developers. It holds
 * the build, the device and the installed extensions, nothing of the user's library or accounts.
 */
internal fun crashLogHeader(
    appId: String,
    versionCode: Long,
    info: DebugInfo,
    extensions: List<LoadedExtension>,
): String =
    buildString {
        val commit = info.commitSha.ifEmpty { "local" }

        appendLine("App ID: $appId")
        appendLine(
            "App version: ${info.versionName} (${info.buildType}, $commit, $versionCode, ${info.buildTime ?: "-"})",
        )
        appendLine("Android version: ${info.androidVersion}")
        appendLine("Device: ${info.model}")
        appendLine("ABIs: ${info.abis.joinToString()}")
        appendLine("WebView: ${info.webView ?: "none"}")

        if (extensions.isNotEmpty()) {
            appendLine()
            appendLine("Installed extensions")
            extensions
                .sortedBy(LoadedExtension::name)
                .forEach { extension ->
                    appendLine(
                        "${extension.name} (${extension.pkgName}) ${extension.versionName} " +
                            "[${extension.versionCode}, lib ${extension.libVersion}]",
                    )
                }
        }
    }
