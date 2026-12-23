@file:Suppress("MissingUseCall") // MockWebServer owns the dispatcher and the response buffers.

package eu.kanade.tachiyomi.extension

import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File

class ExtensionInstallCoordinatorTest {
    @TempDir
    lateinit var root: File

    private val server = MockWebServer()
    private val store = FakeTrustedExtensionStore()
    private val trust = ExtensionTrust(store)
    private val installed = mutableListOf<String>()
    private val pool = realThreadDispatcher()

    private var archived: ExtensionPackage = extensionPackage(versionCode = 3)
    private var installFailure: InstallFailure? = null
    private var onInstallerRan: suspend () -> Unit = {}
    private var onInstalled: suspend (String) -> Unit = {}

    private val packages =
        object : ExtensionPackages {
            override fun archive(file: File): ExtensionPackage? = archived

            override fun find(pkgName: String): ExtensionPackage? = null

            override fun all(): List<ExtensionPackage> = emptyList()
        }

    private val installer =
        object : ExtensionInstaller {
            override suspend fun install(
                apk: File,
                extension: ExtensionPackage,
            ): InstallFailure? {
                installed += apk.readText()
                onInstallerRan()

                return installFailure
            }
        }

    @BeforeEach
    fun setUp() {
        server.start()
        server.enqueue(MockResponse.Builder().body(Buffer().writeUtf8("apk-bytes")).build())
    }

    @AfterEach
    fun tearDown() {
        server.close()
        pool.close()
    }

    private fun extension(pkgName: String = TEST_PACKAGE) =
        AvailableExtension(
            name = "Test",
            pkgName = pkgName,
            versionName = "1.6.3",
            versionCode = 3,
            libVersion = 1.6,
            lang = "en",
            isNsfw = false,
            apkName = server.url("/apk/test.apk").toString(),
            iconUrl = "",
            sources = emptyList(),
            repoUrl = "",
        )

    private suspend fun run(extension: AvailableExtension = extension()): List<InstallState> =
        ExtensionInstallCoordinator(
            downloader = InstallerDownloader({ OkHttpClient() }, File(root, "dl"), pool),
            verifier = InstallerApkVerifier(packages),
            installer = installer,
            trust = trust,
            ioDispatcher = pool,
            onInstalled = { pkgName -> onInstalled(pkgName) },
        ).install(extension).toList()

    private fun downloaded() = File(root, "dl").list().orEmpty().toList()

    @Test
    fun `installs and learns the signer of an extension the app installed`() =
        runTest {
            val states = run()

            assertEquals(InstallState.Pending, states.first())
            assertEquals(listOf(InstallState.Installing, InstallState.Installed), states.takeLast(2))
            assertEquals(listOf("apk-bytes"), installed)
            assertEquals(emptyList<String>(), downloaded())
            assertTrue(trust.isTrusted(extensionPackage(versionCode = 99), isInstalledByApp = false))
        }

    @Test
    fun `reports the installed package after it trusted the signers`() =
        runTest {
            val calls = mutableListOf<Pair<String, Boolean>>()

            onInstalled = { pkgName ->
                calls += pkgName to trust.isTrusted(extensionPackage(versionCode = 99), isInstalledByApp = false)
            }

            run()

            assertEquals(listOf(TEST_PACKAGE to true), calls)
        }

    @Test
    fun `a cancel right after the install still trusts and loads the extension`() =
        runTest {
            val loaded = mutableListOf<String>()
            val job =
                launch(start = CoroutineStart.LAZY) {
                    run()
                }

            onInstallerRan = { job.cancel() }
            onInstalled = { pkgName ->
                yield()
                loaded += pkgName
            }

            job.join()

            assertTrue(job.isCancelled)
            assertEquals(listOf(TEST_PACKAGE), loaded)
            assertEquals(emptyList<String>(), downloaded())
        }

    @Test
    fun `does not report a package that failed to install`() =
        runTest {
            val calls = mutableListOf<String>()

            installFailure = InstallFailure.SystemRefused(status = 1, message = "blocked")
            onInstalled = { calls += it }

            run()

            assertTrue(calls.isEmpty())
        }

    @Test
    fun `a package that the broadcast loaded as untrusted is loaded again after the install`() =
        runTest {
            val fakePackages = FakeExtensionPackages()
            val manager =
                ExtensionManager(
                    packages = fakePackages,
                    privateStore = PrivateExtensionStore(File(root, "exts")),
                    loader =
                        ExtensionLoader(
                            trust = trust,
                            classLoaderFactory = { requireNotNull(javaClass.classLoader) },
                            isNsfwAllowed = { false },
                        ),
                    extensionTrust = trust,
                    registry = SourceRegistry(),
                    fetchAvailable = { RepoFetchResult(emptyList(), emptyList()) },
                    isInstalledByApp = { false },
                    ioDispatcher = pool,
                )

            // The package broadcast of a system install reaches the manager before the coordinator trusts the signer.
            onInstallerRan = {
                fakePackages.install(archived)
                manager.onPackageAdded(TEST_PACKAGE)
            }

            onInstalled = { manager.onPackageAdded(it) }

            assertEquals(InstallState.Installed, run().last())
            assertEquals(listOf(TEST_PACKAGE), manager.installed.value.map { it.pkgName })
            assertTrue(manager.untrusted.value.isEmpty())
        }

    @Test
    fun `does not install a package with another name and deletes the download`() =
        runTest {
            archived = extensionPackage(pkgName = "eu.evil.app", versionCode = 3)

            val last = run().last()

            assertEquals(
                InstallState.Error(InstallFailure.PackageMismatch(expected = TEST_PACKAGE, actual = "eu.evil.app")),
                last,
            )
            assertTrue(installed.isEmpty())
            assertEquals(emptyList<String>(), downloaded())
            assertFalse(trust.isTrusted(extensionPackage(versionCode = 99), isInstalledByApp = false))
        }

    @Test
    fun `does not install a version below the announced one`() =
        runTest {
            archived = extensionPackage(versionCode = 2)

            assertEquals(
                InstallState.Error(InstallFailure.VersionTooOld(expectedAtLeast = 3, actual = 2)),
                run().last(),
            )
            assertTrue(installed.isEmpty())
        }

    @Test
    fun `reports an installer failure, deletes the download and trusts no signer`() =
        runTest {
            val refusal = InstallFailure.SystemRefused(status = 1, message = "blocked")

            installFailure = refusal

            assertEquals(InstallState.Error(refusal), run().last())
            assertEquals(emptyList<String>(), downloaded())
            assertFalse(trust.isTrusted(extensionPackage(versionCode = 99), isInstalledByApp = false))
        }

    @Test
    fun `rejects a package name that is a path without a request`() =
        runTest {
            val last = run(extension(pkgName = "../evil")).last()

            assertEquals(InstallState.Error(InstallFailure.InvalidPackageName), last)
            assertEquals(0, server.requestCount)
        }
}
