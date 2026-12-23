package eu.kanade.tachiyomi.ui.main

import android.app.Application
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import androidx.test.core.app.ApplicationProvider
import eu.kanade.tachiyomi.extension.ExtensionMetadata
import eu.kanade.tachiyomi.extension.ExtensionPackage
import eu.kanade.tachiyomi.extension.ExtensionPackages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.io.File

@RunWith(RobolectricTestRunner::class)
class ExtensionLinksTest {
    private val application = ApplicationProvider.getApplicationContext<Application>()
    private val links = ExtensionLinks(application = application, packages = OneExtension)

    @Test
    fun `a link an extension handles opens that extension, not a browser`() {
        install(pkgName = "com.browser", activity = "com.browser.Main")
        install(pkgName = EXTENSION, activity = "$EXTENSION.UrlActivity")

        val intent = links.intentFor(LINK)

        assertEquals(ComponentName(EXTENSION, "$EXTENSION.UrlActivity"), intent?.component)
        assertEquals(Intent.ACTION_VIEW, intent?.action)
        assertEquals(LINK, intent?.dataString)
    }

    @Test
    fun `plain text and a link no extension handles open nothing`() {
        install(pkgName = "com.browser", activity = "com.browser.Main")

        assertNull(links.intentFor(LINK))
        assertNull(links.intentFor("one piece"))
    }

    private fun install(
        pkgName: String,
        activity: String,
    ) {
        val component = ComponentName(pkgName, activity)
        val packageManager = shadowOf(application.packageManager)
        val filter =
            IntentFilter(Intent.ACTION_VIEW).apply {
                addCategory(Intent.CATEGORY_DEFAULT)
                addDataScheme("https")
                addDataAuthority("mangadex.org", null)
            }

        packageManager.addOrUpdateActivity(
            ActivityInfo().apply {
                packageName = pkgName
                name = activity
                exported = true
            },
        )
        packageManager.addIntentFilterForActivity(component, filter)
    }

    private object OneExtension : ExtensionPackages {
        override fun archive(file: File): ExtensionPackage? = null

        override fun find(pkgName: String): ExtensionPackage? = if (pkgName == EXTENSION) PACKAGE else null

        override fun all(): List<ExtensionPackage> = listOf(PACKAGE)
    }

    private companion object {
        const val EXTENSION = "eu.kanade.tachiyomi.extension.all.mangadex"
        const val LINK = "https://mangadex.org/title/1"

        val PACKAGE =
            ExtensionPackage(
                pkgName = EXTENSION,
                name = "MangaDex",
                versionName = "1.6.1",
                versionCode = 1L,
                sourceDir = "",
                signers = emptyList(),
                signerHistory = emptyList(),
                metadata = ExtensionMetadata.from(bundle = null),
                isShared = true,
            )
    }
}
