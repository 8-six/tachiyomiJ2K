package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class PrivateExtensionStoreTest {
    @TempDir
    lateinit var directory: File

    private val installed = mutableMapOf<String, ExtensionPackage>()
    private val archives = mutableMapOf<String, ExtensionPackage>()
    private val packages =
        object : ExtensionPackages {
            // The APK content is the key of the package it stands for.
            override fun archive(file: File): ExtensionPackage? = archives[file.readText()]

            override fun find(pkgName: String): ExtensionPackage? = installed[pkgName]

            override fun all(): List<ExtensionPackage> = installed.values.toList()
        }

    private fun store() = PrivateExtensionStore(File(directory, "exts"))

    private fun apk(
        content: String,
        extension: ExtensionPackage?,
    ): File {
        extension?.let { archives[content] = it }

        return File(directory, "source-$content.apk").apply { writeText(content) }
    }

    private fun rejection(result: PrivateInstallResult): PrivateInstallRejection =
        assertInstanceOf(PrivateInstallResult.Rejected::class.java, result).reason

    @Test
    fun `installs a signed extension as a read-only private file`() {
        val store = store()

        val result = store.install(apk("one", extensionPackage()), packages)

        assertEquals(PrivateInstallResult.Installed(TEST_PACKAGE, isReplacement = false), result)
        val file = store.file(TEST_PACKAGE)

        assertEquals("one", file.readText())
        assertFalse(file.canWrite())
        assertEquals(listOf(file), store.files())
    }

    @Test
    fun `replaces an installed extension with a newer version of the same signer`() {
        val store = store()

        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("one", extensionPackage(versionCode = 1)), packages)

        val result = store.install(apk("two", extensionPackage(versionCode = 2)), packages)

        assertEquals(PrivateInstallResult.Installed(TEST_PACKAGE, isReplacement = true), result)
        assertEquals("two", store.file(TEST_PACKAGE).readText())
    }

    @Test
    fun `accepts a rotated key that keeps the old certificate in its history`() {
        installed[TEST_PACKAGE] = extensionPackage(signers = listOf("aa"))
        val rotated =
            extensionPackage(versionCode = 2, signers = listOf("bb")).copy(signerHistory = listOf("aa", "bb"))

        val result = store().install(apk("rot", rotated), packages)

        assertInstanceOf(PrivateInstallResult.Installed::class.java, result)
    }

    @Test
    fun `rejects a downgrade and keeps the installed file`() {
        val store = store()

        store.install(apk("new", extensionPackage(versionCode = 5)), packages)
        installed[TEST_PACKAGE] = extensionPackage(versionCode = 5)

        val result = store.install(apk("old", extensionPackage(versionCode = 4)), packages)

        assertEquals(PrivateInstallRejection.Downgrade, rejection(result))
        assertEquals("new", store.file(TEST_PACKAGE).readText())
    }

    @Test
    fun `rejects an update signed by another publisher`() {
        installed[TEST_PACKAGE] = extensionPackage(signers = listOf("aa"))

        val result = store().install(apk("evil", extensionPackage(versionCode = 2, signers = listOf("zz"))), packages)

        assertEquals(PrivateInstallRejection.SignerMismatch, rejection(result))
    }

    @Test
    fun `rejects an unsigned APK`() {
        val result = store().install(apk("unsigned", extensionPackage(signers = emptyList())), packages)

        assertEquals(PrivateInstallRejection.NotSigned, rejection(result))
    }

    @Test
    fun `rejects a file that is not an extension`() {
        val result = store().install(apk("plain", null), packages)

        assertEquals(PrivateInstallRejection.NotAnExtension, rejection(result))
    }

    @Test
    fun `rejects a package name that could leave the directory`() {
        val result = store().install(apk("path", extensionPackage(pkgName = "../../evil")), packages)

        assertEquals(PrivateInstallRejection.InvalidPackageName, rejection(result))
        assertFalse(File(directory, "evil.ext").exists())
    }

    @Test
    fun `leaves no staging file after a rejection`() {
        val store = store()

        store.install(apk("plain", null), packages)

        assertTrue(File(directory, "exts").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun `uninstall removes the file`() {
        val store = store()

        store.install(apk("one", extensionPackage()), packages)

        assertTrue(store.uninstall(TEST_PACKAGE))
        assertTrue(store.files().isEmpty())
    }

    @Test
    fun `file refuses an invalid package name`() {
        assertTrue(runCatching { store().file("../x") }.isFailure)
    }

    @Test
    fun `the newer package wins and the shared one wins a tie`() {
        val shared = extensionPackage(versionCode = 3)
        val private = extensionPackage(versionCode = 3).copy(isShared = false)
        val newerPrivate = private.copy(versionCode = 4)

        assertEquals(shared, selectExtensionPackage(shared, private))
        assertEquals(newerPrivate, selectExtensionPackage(shared, newerPrivate))
        assertEquals(shared, selectExtensionPackage(shared, null))
        assertEquals(private, selectExtensionPackage(null, private))
    }
}
