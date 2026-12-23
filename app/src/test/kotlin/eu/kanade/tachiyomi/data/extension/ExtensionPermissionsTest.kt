package eu.kanade.tachiyomi.data.extension

import android.Manifest
import android.content.pm.PackageManager
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ExtensionPermissionsTest {
    // The system drops the request in silence when the permission is not declared, so nothing else would notice.
    @Test
    fun `the app may ask to install and uninstall extensions`() {
        val context = RuntimeEnvironment.getApplication()
        val info = context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
        val declared = info.requestedPermissions.orEmpty().toList()

        assertTrue(Manifest.permission.REQUEST_INSTALL_PACKAGES in declared)
        assertTrue(Manifest.permission.REQUEST_DELETE_PACKAGES in declared)
    }
}
