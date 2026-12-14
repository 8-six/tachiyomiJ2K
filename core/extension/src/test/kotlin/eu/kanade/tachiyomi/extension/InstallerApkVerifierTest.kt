package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.io.File

class InstallerApkVerifierTest {
    private var archived: ExtensionPackage? = null

    private val packages =
        object : ExtensionPackages {
            override fun archive(file: File): ExtensionPackage? = archived

            override fun find(pkgName: String): ExtensionPackage? = null

            override fun all(): List<ExtensionPackage> = emptyList()
        }

    private fun verify(
        expected: String = TEST_PACKAGE,
        minVersionCode: Long = 5,
    ) = InstallerApkVerifier(packages).verify(File("a.apk"), expected, minVersionCode)

    private fun rejected(result: InstallerVerification) = (result as InstallerVerification.Rejected).reason

    @Test
    fun `accepts the announced package at the announced version`() {
        val extension = extensionPackage(versionCode = 5)

        archived = extension

        assertEquals(InstallerVerification.Verified(extension), verify())
    }

    @Test
    fun `accepts a newer version than announced`() {
        archived = extensionPackage(versionCode = 9)

        assertEquals(true, verify() is InstallerVerification.Verified)
    }

    @Test
    fun `rejects a different package name`() {
        archived = extensionPackage(pkgName = "eu.evil.app", versionCode = 5)

        assertEquals(
            InstallFailure.PackageMismatch(expected = TEST_PACKAGE, actual = "eu.evil.app"),
            rejected(verify()),
        )
    }

    @Test
    fun `rejects an older version than announced`() {
        archived = extensionPackage(versionCode = 4)

        assertEquals(InstallFailure.VersionTooOld(expectedAtLeast = 5, actual = 4), rejected(verify()))
    }

    @Test
    fun `rejects a file that is not an extension`() {
        archived = null

        assertEquals(InstallFailure.NotAnExtension, rejected(verify()))
    }

    @Test
    fun `rejects an unsigned package`() {
        archived = extensionPackage(versionCode = 5, signers = emptyList())

        assertEquals(InstallFailure.NotSigned, rejected(verify()))
    }
}
