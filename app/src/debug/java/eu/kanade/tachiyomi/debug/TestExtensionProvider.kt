package eu.kanade.tachiyomi.debug

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Build
import androidx.core.content.pm.PackageInfoCompat
import androidx.preference.PreferenceManager
import eu.kanade.tachiyomi.util.lang.Hash
import java.io.File

// 8SIX -->

/**
 * Debug-only. Seeds a test build with an extension repo and the extensions bundled under
 * the `.apk` files in `assets/testext` (see `testext/README.md`), so the app can be exercised on devices that
 * cannot install extension APKs (for example cloud device farms with a work policy).
 *
 * The extensions are copied to the app's private extension directory, which the extension loader
 * already reads, and trusted. Runs from a [ContentProvider] so it finishes before `Application`
 * starts loading extensions. Does nothing when no extension is bundled.
 */
class TestExtensionProvider : ContentProvider() {
    override fun onCreate(): Boolean {
        val context = context ?: return false
        runCatching {
            val apks =
                context.assets
                    .list(ASSET_DIR)
                    ?.filter { it.endsWith(".apk") }
                    .orEmpty()
            if (apks.isEmpty()) return true

            val prefs = PreferenceManager.getDefaultSharedPreferences(context)
            val dir = File(context.filesDir, "exts").apply { mkdirs() }
            val trusted = prefs.getStringSet(TRUSTED_KEY, emptySet()).orEmpty().toMutableSet()

            apks.forEach { name ->
                val tmp = File(context.cacheDir, name)
                context.assets.open("$ASSET_DIR/$name").use { input -> tmp.outputStream().use { input.copyTo(it) } }
                @Suppress("DEPRECATION")
                val flags =
                    PackageManager.GET_SIGNATURES or
                        (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) PackageManager.GET_SIGNING_CERTIFICATES else 0)
                val info = context.packageManager.getPackageArchiveInfo(tmp.absolutePath, flags)
                if (info != null) {
                    val target = File(dir, "${info.packageName}.ext")
                    if (target.exists()) target.setWritable(true)
                    tmp.copyTo(target, overwrite = true)
                    target.setReadOnly()
                    signatureHashes(info).lastOrNull()?.let { hash ->
                        trusted.removeAll { it.startsWith("${info.packageName}:") }
                        trusted += "${info.packageName}:${PackageInfoCompat.getLongVersionCode(info)}:$hash"
                    }
                }
                tmp.delete()
            }

            val editor = prefs.edit().putStringSet(TRUSTED_KEY, trusted)
            // Added once, so that removing it in the app sticks.
            if (!prefs.getBoolean(REPO_SEEDED_KEY, false)) {
                val repos = prefs.getStringSet(REPOS_KEY, emptySet()).orEmpty() + REPO_URL
                editor.putStringSet(REPOS_KEY, repos).putBoolean(REPO_SEEDED_KEY, true)
            }
            editor.apply()
        }
        return true
    }

    @Suppress("DEPRECATION")
    private fun signatureHashes(info: android.content.pm.PackageInfo): List<String> {
        val signatures =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val signing = info.signingInfo ?: return emptyList()
                if (signing.hasMultipleSigners()) signing.apkContentsSigners else signing.signingCertificateHistory
            } else {
                info.signatures
            }
        return signatures?.map { Hash.sha256(it.toByteArray()) }.orEmpty()
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null

    override fun insert(
        uri: Uri,
        values: ContentValues?,
    ): Uri? = null

    override fun delete(
        uri: Uri,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    override fun update(
        uri: Uri,
        values: ContentValues?,
        selection: String?,
        selectionArgs: Array<out String>?,
    ): Int = 0

    private companion object {
        const val ASSET_DIR = "testext"
        const val TRUSTED_KEY = "trusted_extensions"
        const val REPOS_KEY = "extension_repos"
        const val REPO_SEEDED_KEY = "debug_test_repo_seeded"
        const val REPO_URL = "https://github.com/keiyoushi/extensions/raw/repo/index.pb"
    }
}
// 8SIX <--
