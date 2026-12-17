package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import java.io.File

class PreferredExtensionInstallerTest {
    @TempDir
    lateinit var directory: File

    private val system = RecordingExtensionInstaller()
    private val shizuku = RecordingExtensionInstaller()
    private val private = RecordingExtensionInstaller()
    private val privateCopies = mutableSetOf<String>()

    private var mode = ExtensionInstallerMode.PACKAGE_INSTALLER

    private val installer =
        PreferredExtensionInstaller(
            mode = { mode },
            system = system,
            shizuku = shizuku,
            private = private,
            isPrivatelyInstalled = { pkgName -> pkgName in privateCopies },
        )

    private suspend fun install(pkgName: String = TEST_PACKAGE) {
        installer.install(File(directory, "extension.apk"), extensionPackage(pkgName = pkgName))
    }

    @Test
    fun `installs with the package installer by default`() =
        runTest {
            install()

            assertEquals(listOf(TEST_PACKAGE), system.installed)
            assertEquals(emptyList<String>(), shizuku.installed + private.installed)
        }

    @Test
    fun `installs through shizuku in the shizuku mode`() =
        runTest {
            mode = ExtensionInstallerMode.SHIZUKU

            install()

            assertEquals(listOf(TEST_PACKAGE), shizuku.installed)
            assertEquals(emptyList<String>(), system.installed + private.installed)
        }

    @Test
    fun `installs privately in the private mode`() =
        runTest {
            mode = ExtensionInstallerMode.PRIVATE

            install()

            assertEquals(listOf(TEST_PACKAGE), private.installed)
            assertEquals(emptyList<String>(), system.installed + shizuku.installed)
        }

    @Test
    fun `updates a private copy privately in the package installer mode`() =
        runTest {
            privateCopies += "eu.private.ext"

            install(pkgName = "eu.private.ext")
            install()

            assertEquals(listOf("eu.private.ext"), private.installed)
            assertEquals(listOf(TEST_PACKAGE), system.installed)
        }

    @Test
    fun `reads the mode again for each install`() =
        runTest {
            install()
            mode = ExtensionInstallerMode.SHIZUKU
            install()

            assertEquals(listOf(TEST_PACKAGE), system.installed)
            assertEquals(listOf(TEST_PACKAGE), shizuku.installed)
        }

    @ParameterizedTest
    @CsvSource("0, PACKAGE_INSTALLER", "1, SHIZUKU", "2, PRIVATE", "3, PACKAGE_INSTALLER", "-1, PACKAGE_INSTALLER")
    fun `reads the stored J2K installer value`(
        value: Int,
        expected: ExtensionInstallerMode,
    ) {
        assertEquals(expected, ExtensionInstallerMode.fromValue(value))
    }
}
