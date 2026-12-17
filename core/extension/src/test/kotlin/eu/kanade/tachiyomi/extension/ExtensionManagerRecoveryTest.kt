package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class ExtensionManagerRecoveryTest {
    @TempDir
    lateinit var directory: File

    private val store: PrivateExtensionStore
        get() = PrivateExtensionStore(File(directory, EXTS_DIRECTORY))

    private val trust = ExtensionTrust(FakeTrustedExtensionStore())
    private val registry = SourceRegistry()

    private fun validPackage(versionCode: Long = 1) =
        extensionPackage(
            pkgName = TEST_PACKAGE,
            versionCode = versionCode,
            metadata = extensionMetadata(sourceClasses = CATALOGUE),
        )

    private fun brokenPackage(versionCode: Long = 2) =
        extensionPackage(
            pkgName = TEST_PACKAGE,
            versionCode = versionCode,
            metadata = extensionMetadata(sourceClasses = MISSING),
        )

    private fun packages(
        store: PrivateExtensionStore,
        contents: Map<String, ExtensionPackage>,
    ) = object : ExtensionPackages {
        override fun archive(file: File): ExtensionPackage? = contents[file.readText()]

        override fun find(pkgName: String): ExtensionPackage? = store.file(pkgName).takeIf { it.isFile }?.let(::archive)

        override fun all(): List<ExtensionPackage> = store.files().mapNotNull(::archive)
    }

    private fun TestScope.manager(
        packages: ExtensionPackages,
        store: PrivateExtensionStore,
    ): ExtensionManager {
        val loader =
            ExtensionLoader(
                trust = trust,
                classLoaderFactory = { requireNotNull(ExtensionManagerRecoveryTest::class.java.classLoader) },
                isNsfwAllowed = { true },
            )

        return ExtensionManager(
            packages = packages,
            privateStore = store,
            loader = loader,
            extensionTrust = trust,
            registry = registry,
            fetchAvailable = { RepoFetchResult(extensions = emptyList(), failures = emptyList()) },
            isInstalledByApp = { true },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private fun seed(
        current: String,
        previous: String,
    ): PrivateExtensionStore {
        val store = store
        val exts = File(directory, EXTS_DIRECTORY).apply { mkdirs() }

        File(exts, "$TEST_PACKAGE.ext").writeText(current)
        File(exts, "$TEST_PACKAGE.prev").writeText(previous)

        return store
    }

    @Test
    fun `a failing private update rolls back to the previous copy on reload`() =
        runTest {
            val old = validPackage(versionCode = 1)
            val broken = brokenPackage(versionCode = 2)
            val store = seed(current = "new", previous = "old")
            val packages = packages(store, mapOf("old" to old, "new" to broken))
            val manager = manager(packages, store)

            manager.reloadInstalled()

            assertEquals(listOf(1L), manager.installed.value.map { it.versionCode })
            assertEquals("old", store.file(TEST_PACKAGE).readText())
            assertEquals("new", File(File(directory, EXTS_DIRECTORY), "$TEST_PACKAGE.failed").readText())
            assertFalse(store.hasPrevious(TEST_PACKAGE))
            assertEquals(listOf("Catalogue"), registry.sources.map { it.name })
        }

    @Test
    fun `a failing private update rolls back on the replaced event`() =
        runTest {
            val old = validPackage(versionCode = 1)
            val broken = brokenPackage(versionCode = 2)
            val store = seed(current = "new", previous = "old")
            val packages = packages(store, mapOf("old" to old, "new" to broken))
            val manager = manager(packages, store)

            manager.onPackageReplaced(TEST_PACKAGE)

            assertEquals(listOf(1L), manager.installed.value.map { it.versionCode })
            assertEquals("old", store.file(TEST_PACKAGE).readText())
            assertFalse(store.hasPrevious(TEST_PACKAGE))
        }

    @Test
    fun `a failing previous copy is kept consumed without another rollback loop`() =
        runTest {
            val oldBroken = brokenPackage(versionCode = 1)
            val broken = brokenPackage(versionCode = 2)
            val store = seed(current = "new", previous = "old")
            val packages = packages(store, mapOf("old" to oldBroken, "new" to broken))
            val manager = manager(packages, store)

            manager.reloadInstalled()

            assertTrue(manager.installed.value.isEmpty())
            assertTrue(registry.sources.isEmpty())
            assertEquals("old", store.file(TEST_PACKAGE).readText())
            assertFalse(store.hasPrevious(TEST_PACKAGE))
        }

    @Test
    fun `an interrupted rollback is recovered from the previous copy before the next load`() =
        runTest {
            val old = validPackage(versionCode = 1)
            val exts = File(directory, EXTS_DIRECTORY).apply { mkdirs() }

            File(exts, "$TEST_PACKAGE.prev").writeText("old")
            File(exts, "$TEST_PACKAGE.failed").writeText("new")

            val store = store
            val packages = packages(store, mapOf("old" to old))
            val manager = manager(packages, store)

            manager.reloadInstalled()

            assertEquals(listOf(1L), manager.installed.value.map { it.versionCode })
            assertEquals("old", store.file(TEST_PACKAGE).readText())
            assertFalse(store.hasPrevious(TEST_PACKAGE))
        }

    @Test
    fun `uninstalling a private copy removes it and its sources`() =
        runTest {
            val store = seed(current = "old", previous = "older")
            val packages = packages(store, mapOf("old" to validPackage()))
            val manager = manager(packages, store)

            manager.reloadInstalled()
            val isRemoved = manager.uninstallPrivate(TEST_PACKAGE)

            assertTrue(isRemoved)
            assertEquals(emptyList<LoadedExtension>(), manager.installed.value)
            assertEquals(emptyList<String>(), registry.sources.map { it.name })
            assertFalse(store.file(TEST_PACKAGE).isFile)
            assertFalse(store.hasPrevious(TEST_PACKAGE))
        }

    @Test
    fun `uninstalling a package without a private copy reports nothing removed`() =
        runTest {
            val store = store
            val manager = manager(packages(store, emptyMap()), store)

            assertFalse(manager.uninstallPrivate(TEST_PACKAGE))
        }

    private companion object {
        const val EXTS_DIRECTORY = "exts"
        const val CATALOGUE = ".TestExtensionSources\$Catalogue"
        const val MISSING = ".MissingSource"
    }
}
