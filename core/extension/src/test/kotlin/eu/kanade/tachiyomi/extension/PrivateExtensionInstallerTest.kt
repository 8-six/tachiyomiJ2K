package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class PrivateExtensionInstallerTest {
    @TempDir
    lateinit var directory: File

    private val installed = mutableMapOf<String, ExtensionPackage>()
    private val packages =
        object : ExtensionPackages {
            // The APK content is the version code of the package it stands for.
            override fun archive(file: File): ExtensionPackage? =
                extensionPackage(versionCode = file.readText().toLong())

            override fun find(pkgName: String): ExtensionPackage? = installed[pkgName]

            override fun all(): List<ExtensionPackage> = installed.values.toList()
        }

    private fun TestScope.installer(store: PrivateExtensionStore) =
        PrivateExtensionInstaller(store, packages, StandardTestDispatcher(testScheduler))

    private fun apk(versionCode: Long): File = File(directory, "v$versionCode.apk").apply { writeText("$versionCode") }

    @Test
    fun `an installed extension has no failure and lands in the store`() =
        runTest {
            val store = PrivateExtensionStore(File(directory, "exts"))

            val failure = installer(store).install(apk(2), extensionPackage(versionCode = 2))

            assertNull(failure)
            assertEquals("2", store.file(TEST_PACKAGE).readText())
        }

    @Test
    fun `a downgrade is a rejection and keeps the installed file`() =
        runTest {
            val store = PrivateExtensionStore(File(directory, "exts"))
            val installer = installer(store)

            installer.install(apk(5), extensionPackage(versionCode = 5))
            installed[TEST_PACKAGE] = extensionPackage(versionCode = 5)

            val failure = installer.install(apk(4), extensionPackage(versionCode = 4))

            assertEquals(InstallFailure.Rejected(PrivateInstallRejection.Downgrade), failure)
            assertEquals("5", store.file(TEST_PACKAGE).readText())
        }

    @Test
    fun `an unsigned package is a rejection`() =
        runTest {
            val unsigned =
                object : ExtensionPackages {
                    override fun archive(file: File): ExtensionPackage? = extensionPackage(signers = emptyList())

                    override fun find(pkgName: String): ExtensionPackage? = null

                    override fun all(): List<ExtensionPackage> = emptyList()
                }

            val store = PrivateExtensionStore(File(directory, "exts"))
            val installer = PrivateExtensionInstaller(store, unsigned, StandardTestDispatcher(testScheduler))

            val failure = installer.install(apk(1), extensionPackage())

            assertEquals(InstallFailure.Rejected(PrivateInstallRejection.NotSigned), failure)
        }
}
