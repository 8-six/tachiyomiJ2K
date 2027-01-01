package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.io.IOException

@OptIn(ExperimentalCoroutinesApi::class)
class ExtensionManagerTest {
    @TempDir
    lateinit var directory: File

    private val packages = FakeExtensionPackages()
    private val trust = ExtensionTrust(FakeTrustedExtensionStore())
    private val registry = SourceRegistry()
    private var fetch: suspend () -> RepoFetchResult = {
        RepoFetchResult(extensions = emptyList(), failures = emptyList())
    }

    private fun TestScope.manager(): ExtensionManager {
        val loader =
            ExtensionLoader(
                trust = trust,
                classLoaderFactory = { requireNotNull(ExtensionManagerTest::class.java.classLoader) },
                isNsfwAllowed = { false },
            )

        return ExtensionManager(
            packages = packages,
            privateStore = PrivateExtensionStore(File(directory, "exts")),
            loader = loader,
            extensionTrust = trust,
            registry = registry,
            fetchAvailable = { fetch() },
            isInstalledByApp = { false },
            ioDispatcher = StandardTestDispatcher(testScheduler),
        )
    }

    private fun trustedPackage(
        pkgName: String,
        sourceClass: String = CATALOGUE,
        versionCode: Long = 1,
    ): ExtensionPackage =
        extensionPackage(
            pkgName = pkgName,
            versionCode = versionCode,
            metadata = extensionMetadata(sourceClasses = sourceClass),
        ).also { trust.trust(it) }

    private fun untrustedPackage(
        pkgName: String,
        versionCode: Long = 1,
    ): ExtensionPackage =
        extensionPackage(
            pkgName = pkgName,
            versionCode = versionCode,
            signers = listOf("bb"),
            metadata = extensionMetadata(sourceClasses = SPANISH),
        )

    private fun offered(
        pkgName: String,
        repoUrl: String,
    ) = AvailableExtension(
        name = "Offered",
        pkgName = pkgName,
        versionName = "1.6.1",
        versionCode = 1,
        libVersion = 1.6,
        lang = "en",
        isNsfw = false,
        apkName = "offered.apk",
        iconUrl = "",
        sources = emptyList(),
        repoUrl = repoUrl,
    )

    @Test
    fun `a package that is added loads and registers its sources`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one"))
            manager.onPackageAdded("a.one")

            assertEquals(listOf("a.one"), manager.installed.value.map { it.pkgName })
            assertEquals(listOf("Catalogue"), registry.sources.map { it.name })
        }

    @Test
    fun `a package that is replaced loads the new version`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one", versionCode = 1))
            manager.onPackageAdded("a.one")
            packages.install(trustedPackage("a.one", sourceClass = SPANISH, versionCode = 2))
            manager.onPackageReplaced("a.one")

            assertEquals(listOf(2L), manager.installed.value.map { it.versionCode })
            assertEquals(listOf("Spanish"), registry.sources.map { it.name })
        }

    @Test
    fun `a package that is removed leaves the state and the registry`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one"))
            packages.install(trustedPackage("a.two", sourceClass = SPANISH))
            manager.reloadInstalled()
            packages.uninstall("a.one")
            manager.onPackageRemoved("a.one")

            assertEquals(listOf("a.two"), manager.installed.value.map { it.pkgName })
            assertEquals(listOf("Spanish"), registry.sources.map { it.name })
        }

    @Test
    fun `a package that is not an extension changes nothing`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one"))
            manager.reloadInstalled()
            manager.onPackageAdded("not.an.extension")
            manager.onPackageRemoved("also.not")

            assertEquals(listOf("a.one"), manager.installed.value.map { it.pkgName })
            assertEquals(1, registry.sources.size)
        }

    @Test
    fun `a replaced package that is not trusted leaves the installed list and the registry`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one"))
            manager.onPackageAdded("a.one")
            packages.install(untrustedPackage("a.one", versionCode = 2))
            manager.onPackageReplaced("a.one")

            assertTrue(manager.installed.value.isEmpty())
            assertEquals(listOf("a.one"), manager.untrusted.value.map { it.pkgName })
            assertTrue(registry.sources.isEmpty())
        }

    @Test
    fun `trusting a package moves it to installed and registers its sources`() =
        runTest {
            val manager = manager()

            packages.install(untrustedPackage("a.one"))
            manager.reloadInstalled()

            assertEquals(listOf("a.one"), manager.untrusted.value.map { it.pkgName })
            assertTrue(registry.sources.isEmpty())

            manager.trust("a.one")

            assertTrue(manager.untrusted.value.isEmpty())
            assertEquals(listOf("a.one"), manager.installed.value.map { it.pkgName })
            assertEquals(listOf("Spanish"), registry.sources.map { it.name })
        }

    @Test
    fun `trusting a package loads the others of its signer at once`() =
        runTest {
            val manager = manager()
            val other = untrustedPackage("a.three").copy(signers = listOf("cc"))

            packages.install(untrustedPackage("a.one"))
            packages.install(untrustedPackage("a.two"))
            packages.install(other)
            manager.reloadInstalled()
            manager.trust("a.one")

            assertEquals(listOf("a.three"), manager.untrusted.value.map { it.pkgName })
            assertEquals(setOf("a.one", "a.two"), manager.installed.value.mapTo(mutableSetOf()) { it.pkgName })
            assertEquals(2, registry.sources.size)
        }

    @Test
    fun `trusting a package that is gone does nothing`() =
        runTest {
            val manager = manager()

            manager.trust("gone")

            assertTrue(manager.installed.value.isEmpty())
            assertTrue(manager.untrusted.value.isEmpty())
        }

    @Test
    fun `a failed refresh keeps the extensions of the last one`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one"))
            manager.reloadInstalled()
            fetch =
                {
                    RepoFetchResult(
                        extensions = listOf(offered(pkgName = "a.one", repoUrl = REPO_A)),
                        failures = emptyList(),
                    )
                }

            manager.refreshAvailable()

            val before = manager.statuses.value

            fetch = { RepoFetchResult(emptyList(), listOf(RepoFailure(REPO_A, IOException("offline")))) }

            val failures = manager.refreshAvailable()

            assertEquals(listOf(REPO_A), failures.map { it.indexUrl })
            assertEquals(listOf("a.one"), manager.available.value.map { it.pkgName })
            assertEquals(before, manager.statuses.value)
            assertEquals(
                false,
                manager.statuses.value
                    .getValue("a.one")
                    .isObsolete,
            )
        }

    @Test
    fun `a repository that fails keeps its entries while another one answers`() =
        runTest {
            val manager = manager()

            fetch =
                {
                    RepoFetchResult(
                        extensions =
                            listOf(
                                offered(pkgName = "a.one", repoUrl = REPO_A),
                                offered(pkgName = "b.one", repoUrl = REPO_B),
                            ),
                        failures = emptyList(),
                    )
                }

            manager.refreshAvailable()
            fetch = {
                RepoFetchResult(
                    extensions = listOf(offered(pkgName = "a.two", repoUrl = REPO_A)),
                    failures = listOf(RepoFailure(REPO_B, IOException("offline"))),
                )
            }

            manager.refreshAvailable()

            assertEquals(
                setOf("a.two", "b.one"),
                manager.available.value
                    .map { it.pkgName }
                    .toSet(),
            )
        }

    @Test
    fun `a legacy repository that fails keeps the entries it gave under its base URL`() =
        runTest {
            val manager = manager()

            fetch =
                {
                    RepoFetchResult(listOf(offered(pkgName = "a.one", repoUrl = LEGACY_BASE)), emptyList())
                }

            manager.refreshAvailable()
            fetch = {
                RepoFetchResult(emptyList(), listOf(RepoFailure(LEGACY_BASE + LEGACY_INDEX, IOException("offline"))))
            }

            manager.refreshAvailable()

            assertEquals(listOf("a.one"), manager.available.value.map { it.pkgName })
        }

    @Test
    fun `a repository that answers replaces its entries while a failed legacy one keeps them`() =
        runTest {
            val manager = manager()

            fetch =
                {
                    RepoFetchResult(
                        extensions =
                            listOf(
                                offered(pkgName = "a.old", repoUrl = REPO_A),
                                offered(pkgName = "b.old", repoUrl = LEGACY_BASE),
                            ),
                        failures = emptyList(),
                    )
                }

            manager.refreshAvailable()
            fetch = {
                RepoFetchResult(
                    extensions = listOf(offered(pkgName = "a.new", repoUrl = REPO_A)),
                    failures = listOf(RepoFailure(LEGACY_BASE + LEGACY_INDEX, IOException("offline"))),
                )
            }

            manager.refreshAvailable()

            assertEquals(
                setOf("a.new", "b.old"),
                manager.available.value
                    .map { it.pkgName }
                    .toSet(),
            )
        }

    @Test
    fun `a package that the repositories no longer offer becomes obsolete`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.one"))
            manager.reloadInstalled()
            fetch =
                {
                    RepoFetchResult(
                        extensions = listOf(offered(pkgName = "other", repoUrl = REPO_A)),
                        failures = emptyList(),
                    )
                }

            manager.refreshAvailable()

            assertTrue(
                manager.statuses.value
                    .getValue("a.one")
                    .isObsolete,
            )
        }

    @Test
    fun `concurrent changes end in the state of the device`() =
        runTest {
            val manager = manager()
            val names = (0 until PACKAGE_COUNT).map { "pkg.n$it" }

            names.forEach { packages.install(trustedPackage(it)) }

            val jobs =
                names.flatMap { name ->
                    listOf(
                        async { manager.onPackageAdded(name) },
                        async { manager.onPackageReplaced(name) },
                        async { manager.reloadInstalled() },
                    )
                }

            jobs.awaitAll()

            val removed = names.filterIndexed { index, _ -> index % 2 == 0 }

            removed.forEach { packages.uninstall(it) }
            removed.map { async { manager.onPackageRemoved(it) } }.awaitAll()

            val expected = names - removed.toSet()

            assertEquals(
                expected.toSet(),
                manager.installed.value
                    .map { it.pkgName }
                    .toSet(),
            )
            assertEquals(expected.size, manager.installed.value.size)
            assertEquals(expected.size, registry.sources.size)
        }

    @Test
    fun `an extension that fails to load stays listed until it is gone, and an NSFW one kept out does not`() =
        runTest {
            val manager = manager()

            packages.install(trustedPackage("a.broken", sourceClass = "missing.Source", versionCode = 3))
            packages.install(
                extensionPackage(
                    pkgName = "a.adult",
                    metadata = extensionMetadata(sourceClasses = CATALOGUE, isNsfw = true),
                ).also { trust.trust(it) },
            )
            manager.reloadInstalled()

            assertEquals(listOf("a.broken" to 3L), manager.failed.value.map { it.pkgName to it.versionCode })
            assertEquals(emptyList<LoadedExtension>(), manager.installed.value)

            packages.uninstall("a.broken")
            manager.onPackageRemoved("a.broken")

            assertEquals(emptyList<FailedExtension>(), manager.failed.value)
        }

    private companion object {
        const val PACKAGE_COUNT = 20
        const val CATALOGUE = "eu.kanade.tachiyomi.extension.TestExtensionSources\$Catalogue"
        const val SPANISH = "eu.kanade.tachiyomi.extension.TestExtensionSources\$Spanish"
        const val REPO_A = "https://a.example/index.min.json"
        const val LEGACY_BASE = "https://legacy.example/repo"
        const val LEGACY_INDEX = "/index.min.json"
        const val REPO_B = "https://b.example/index.min.json"
    }
}
