package eu.kanade.tachiyomi.extension

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.file.attribute.PosixFilePermission
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger
import kotlin.concurrent.thread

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
        // canWrite() is always true for root, so look at the permissions themselves.
        assertTrue(Files.getPosixFilePermissions(file.toPath()).none { it in WRITE_PERMISSIONS })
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
    fun `keeps the replaced file as the previous copy`() {
        val store = store()

        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("one", extensionPackage(versionCode = 1)), packages)
        store.install(apk("two", extensionPackage(versionCode = 2)), packages)

        assertTrue(store.hasPrevious(TEST_PACKAGE))
        assertEquals(listOf(store.file(TEST_PACKAGE)), store.files())
    }

    @Test
    fun `a first install and a replacement of a shared package keep no previous copy`() {
        val store = store()

        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("one", extensionPackage(versionCode = 2)), packages)

        assertFalse(store.hasPrevious(TEST_PACKAGE))
    }

    @Test
    fun `rollback restores the previous copy and keeps the failed one aside`() {
        val store = store()

        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("one", extensionPackage(versionCode = 1)), packages)
        store.install(apk("two", extensionPackage(versionCode = 2)), packages)

        assertTrue(store.rollback(TEST_PACKAGE))
        assertEquals("one", store.file(TEST_PACKAGE).readText())
        assertEquals("two", File(File(directory, "exts"), "$TEST_PACKAGE.failed").readText())
        assertFalse(store.hasPrevious(TEST_PACKAGE))
        assertFalse(store.rollback(TEST_PACKAGE))
    }

    @Test
    fun `a package name that could leave the directory has no rollback`() {
        assertTrue(runCatching { store().rollback("../x") }.isFailure)
    }

    @Test
    fun `a rollback interrupted between its two moves recovers from the previous copy on the next start`() {
        val store = store()

        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("one", extensionPackage(versionCode = 1)), packages)
        store.install(apk("two", extensionPackage(versionCode = 2)), packages)

        val failed = File(File(directory, "exts"), "$TEST_PACKAGE.failed")

        Files.move(store.file(TEST_PACKAGE).toPath(), failed.toPath(), StandardCopyOption.ATOMIC_MOVE)

        val next = PrivateExtensionStore(File(directory, "exts"))

        assertEquals(listOf(TEST_PACKAGE), next.recoverInterruptedRollbacks())
        assertEquals("one", next.file(TEST_PACKAGE).readText())
        assertEquals("two", failed.readText())
        assertFalse(next.hasPrevious(TEST_PACKAGE))
    }

    @Test
    fun `recovery leaves a completed replacement and the kept previous copy alone`() {
        val store = store()

        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("one", extensionPackage(versionCode = 1)), packages)
        store.install(apk("two", extensionPackage(versionCode = 2)), packages)

        assertTrue(store.recoverInterruptedRollbacks().isEmpty())
        assertEquals("two", store.file(TEST_PACKAGE).readText())
        assertTrue(store.hasPrevious(TEST_PACKAGE))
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
    fun `rejects an update that gains a signer`() {
        installed[TEST_PACKAGE] = extensionPackage(signers = listOf("aa"))

        val gained = extensionPackage(versionCode = 2, signers = listOf("aa", "bb"))
        val result = store().install(apk("gained", gained), packages)

        assertEquals(PrivateInstallRejection.SignerMismatch, rejection(result))
    }

    @Test
    fun `rejects an older certificate of the same lineage`() {
        installed[TEST_PACKAGE] = extensionPackage(signers = listOf("bb")).copy(signerHistory = listOf("aa", "bb"))

        val older = extensionPackage(versionCode = 2, signers = listOf("aa"))
        val result = store().install(apk("older", older), packages)

        assertEquals(PrivateInstallRejection.SignerMismatch, rejection(result))
    }

    @Test
    fun `concurrent installs cannot leave an older version over a newer one`() {
        val store = store()
        val firstInFind = CountDownLatch(1)
        val release = CountDownLatch(1)
        val findCalls = AtomicInteger()
        val racing =
            object : ExtensionPackages {
                override fun archive(file: File): ExtensionPackage? = archives[file.readText()]

                override fun find(pkgName: String): ExtensionPackage? {
                    val current = store.files().firstOrNull()?.let { file -> archives[file.readText()] }

                    if (findCalls.getAndIncrement() == 0) {
                        firstInFind.countDown()
                        release.await(PAUSE_SECONDS, TimeUnit.SECONDS)
                    }

                    return current
                }

                override fun all(): List<ExtensionPackage> = emptyList()
            }

        val older = apk("old", extensionPackage(versionCode = 4))
        val newer = apk("new", extensionPackage(versionCode = 5))

        val first = thread { store.install(older, racing) }

        firstInFind.await()

        val second = thread { store.install(newer, racing) }

        second.join(BLOCKED_MILLIS)
        release.countDown()
        first.join()
        second.join()

        assertEquals("new", store.file(TEST_PACKAGE).readText())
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

        store.install(apk("two", extensionPackage(versionCode = 2)), packages)
        installed[TEST_PACKAGE] = extensionPackage(versionCode = 1)
        store.install(apk("three", extensionPackage(versionCode = 3)), packages)

        assertTrue(store.uninstall(TEST_PACKAGE))
        assertTrue(store.files().isEmpty())
        assertFalse(store.hasPrevious(TEST_PACKAGE))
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

    private companion object {
        const val PAUSE_SECONDS = 5L
        const val BLOCKED_MILLIS = 300L

        val WRITE_PERMISSIONS =
            setOf(
                PosixFilePermission.OWNER_WRITE,
                PosixFilePermission.GROUP_WRITE,
                PosixFilePermission.OTHERS_WRITE,
            )
    }
}
