package eu.kanade.tachiyomi.core.preferences

import android.net.Uri
import android.os.Environment
import java.io.File

data class PreferenceDefaults(
    val defaultUserAgent: String = DEFAULT_USER_AGENT,
    val isDynamicColorAvailable: Boolean = DynamicColorSupport.isAvailable(),
) {
    val backupDirectory: String by lazy { j2kDirectoryUri("backup") }

    val downloadsDirectory: String by lazy { j2kDirectoryUri("downloads") }

    val defaultTheme: String
        get() = if (isDynamicColorAvailable) "MONET" else "DEFAULT"

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Linux; Android 10; K) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/149.0.0.0 Mobile Safari/537.36"
    }
}

// J2K uses the non-translatable R.string.app_name "TachiyomiJ2K". Keeping that literal preserves
// existing default backup and download folders and ignores the Tachi build variant label.
private const val J2K_APP_NAME = "TachiyomiJ2K"

private fun j2kDirectoryUri(directory: String): String {
    val appDirectory = Environment.getExternalStorageDirectory().absolutePath + File.separator + J2K_APP_NAME

    return Uri.fromFile(File(appDirectory, directory)).toString()
}
