package eu.kanade.tachiyomi.extension

import android.content.pm.PackageInstaller
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ShizukuExtensionInstallerTest {
    @TempDir
    lateinit var directory: File

    private val system = RecordingExtensionInstaller()
    private val fallbacks = mutableListOf<ShizukuFallback>()

    private fun apk(): File = File(directory, "extension.apk").apply { writeText("apk") }

    private suspend fun install(shizuku: FakeShizukuBridge): InstallFailure? =
        ShizukuExtensionInstaller(shizuku = shizuku, fallback = system, onFallback = { fallbacks += it })
            .install(apk(), extensionPackage())

    @Test
    fun `installs through shizuku without asking when it runs with permission`() =
        runTest {
            val shizuku = FakeShizukuBridge(availability = ShizukuAvailability.READY)

            assertNull(install(shizuku))
            assertEquals(listOf("extension.apk"), shizuku.installed)
            assertEquals(0, shizuku.permissionRequests)
            assertEquals(emptyList<String>(), system.installed)
            assertEquals(emptyList<ShizukuFallback>(), fallbacks)
        }

    @Test
    fun `asks for the permission once and installs through shizuku when it is granted`() =
        runTest {
            val shizuku = FakeShizukuBridge(availability = ShizukuAvailability.PERMISSION_NEEDED)

            assertNull(install(shizuku))
            assertEquals(1, shizuku.permissionRequests)
            assertEquals(listOf("extension.apk"), shizuku.installed)
            assertEquals(emptyList<String>(), system.installed)
        }

    @Test
    fun `falls back to the package installer when the permission is denied`() =
        runTest {
            val shizuku =
                FakeShizukuBridge(availability = ShizukuAvailability.PERMISSION_NEEDED, isPermissionGranted = false)

            assertNull(install(shizuku))
            assertEquals(emptyList<String>(), shizuku.installed)
            assertEquals(listOf(TEST_PACKAGE), system.installed)
            assertEquals(listOf(ShizukuFallback.PERMISSION_DENIED), fallbacks)
        }

    @Test
    fun `falls back to the package installer when shizuku is not running`() =
        runTest {
            val shizuku = FakeShizukuBridge(availability = ShizukuAvailability.NOT_RUNNING)

            assertNull(install(shizuku))
            assertEquals(0, shizuku.permissionRequests)
            assertEquals(listOf(TEST_PACKAGE), system.installed)
            assertEquals(listOf(ShizukuFallback.NOT_RUNNING), fallbacks)
        }

    @Test
    fun `falls back to the package installer when shizuku is not installed`() =
        runTest {
            val shizuku = FakeShizukuBridge(availability = ShizukuAvailability.NOT_INSTALLED)

            assertNull(install(shizuku))
            assertEquals(listOf(TEST_PACKAGE), system.installed)
            assertEquals(listOf(ShizukuFallback.NOT_INSTALLED), fallbacks)
        }

    @Test
    fun `reports the failure of a shizuku install without trying the package installer`() =
        runTest {
            val refusal = InstallFailure.SystemRefused(PackageInstaller.STATUS_FAILURE_CONFLICT, "conflict")
            val shizuku = FakeShizukuBridge(installFailure = refusal)

            assertEquals(refusal, install(shizuku))
            assertEquals(emptyList<String>(), system.installed)
            assertEquals(emptyList<ShizukuFallback>(), fallbacks)
        }

    @Test
    fun `reports the failure of the package installer it fell back to`() =
        runTest {
            val blocked = InstallFailure.UnknownSourcesNotAllowed(message = null)
            val installer =
                ShizukuExtensionInstaller(
                    shizuku = FakeShizukuBridge(availability = ShizukuAvailability.NOT_RUNNING),
                    fallback = RecordingExtensionInstaller(failure = blocked),
                    onFallback = { fallbacks += it },
                )

            assertEquals(blocked, installer.install(apk(), extensionPackage()))
            assertEquals(listOf(ShizukuFallback.NOT_RUNNING), fallbacks)
        }
}
