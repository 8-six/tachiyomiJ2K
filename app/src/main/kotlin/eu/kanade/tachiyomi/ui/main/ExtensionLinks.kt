package eu.kanade.tachiyomi.ui.main

import android.annotation.SuppressLint
import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import androidx.core.net.toUri
import dev.zacsweers.metro.Inject
import eu.kanade.tachiyomi.extension.ExtensionPackages

/**
 * J2K's `extensionIntentForText`: a shared link that an installed extension handles goes to that extension, which
 * answers with a search of its own source. A private extension is not known to the system and handles no link.
 */
@Inject
class ExtensionLinks(
    private val application: Application,
    private val packages: ExtensionPackages,
) {
    fun intentFor(text: String): Intent? {
        val link = Intent(Intent.ACTION_VIEW, text.toUri())
        val handler =
            handlers(link)
                .map { info -> info.activityInfo }
                .firstOrNull { activity -> activity.exported && packages.find(activity.packageName) != null }

        return handler?.let { activity -> link.setClassName(activity.packageName, activity.name) }
    }

    // The app holds QUERY_ALL_PACKAGES to find extensions, so it sees their activities too.
    @SuppressLint("QueryPermissionsNeeded")
    private fun handlers(link: Intent): List<ResolveInfo> {
        val packageManager = application.packageManager

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
                link,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
        } else {
            @Suppress("DEPRECATION") // The replacement needs API 33.
            packageManager.queryIntentActivities(link, PackageManager.MATCH_ALL)
        }
    }
}
