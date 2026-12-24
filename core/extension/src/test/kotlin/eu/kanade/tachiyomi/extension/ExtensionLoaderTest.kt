package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.online.HttpSource
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.io.IOException

class ExtensionLoaderTest {
    private val store = FakeTrustedExtensionStore()
    private val trust = ExtensionTrust(store)
    private var classLoaderRequests = 0
    private var isNsfwAllowed = false
    private val loader =
        ExtensionLoader(
            trust = trust,
            classLoaderFactory = {
                classLoaderRequests++
                requireNotNull(ExtensionLoaderTest::class.java.classLoader)
            },
            isNsfwAllowed = { isNsfwAllowed },
        )

    private fun trusted(extension: ExtensionPackage): ExtensionPackage = extension.also { trust.trust(it) }

    private fun failureOf(result: ExtensionLoadResult): LoadFailure =
        assertInstanceOf(ExtensionLoadResult.Failed::class.java, result).failure

    @Test
    fun `loads an HttpSource declared with a relative class name`() {
        val extension = trusted(extensionPackage(pkgName = TEST_PACKAGE))

        val result = loader.load(extension, isInstalledByApp = false)

        val loaded = assertInstanceOf(ExtensionLoadResult.Loaded::class.java, result).extension

        assertInstanceOf(HttpSource::class.java, loaded.sources.single())
        assertEquals("en", loaded.lang)
        assertEquals(1.6, loaded.libVersion)
    }

    @Test
    fun `expands a source factory and reports language all for mixed languages`() {
        val metadata = extensionMetadata(sourceClasses = ".TestExtensionSources\$Factory")
        val extension = trusted(extensionPackage(metadata = metadata))

        val loaded = assertInstanceOf(ExtensionLoadResult.Loaded::class.java, loader.load(extension, false)).extension

        assertEquals(listOf("Catalogue", "Spanish"), loaded.sources.map { it.name })
        assertEquals("all", loaded.lang)
    }

    @Test
    fun `loads several classes separated by semicolons with absolute and relative names`() {
        val classes = "$TEST_PACKAGE.TestExtensionSources\$Catalogue; .TestExtensionSources\$Spanish"
        val extension = trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = classes)))

        val loaded = assertInstanceOf(ExtensionLoadResult.Loaded::class.java, loader.load(extension, false)).extension

        assertEquals(2, loaded.sources.size)
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.3.0", "1.5.12", "1.6.72", "1.7.0"])
    fun `accepts library versions inside the supported range`(versionName: String) {
        val extension = trusted(extensionPackage(versionName = versionName))

        assertInstanceOf(ExtensionLoadResult.Loaded::class.java, loader.load(extension, false))
    }

    @ParameterizedTest
    @ValueSource(strings = ["1.2.9", "1.8.0", "2.0.1", "abc", "1", "NaN.1"])
    fun `rejects library versions outside the supported range`(versionName: String) {
        val extension = trusted(extensionPackage(versionName = versionName))

        val failure = failureOf(loader.load(extension, false))

        assertInstanceOf(LoadFailure.UnsupportedLibVersion::class.java, failure)
        assertEquals(0, classLoaderRequests)
    }

    @Test
    fun `rejects a missing version name`() {
        val failure = failureOf(loader.load(trusted(extensionPackage(versionName = null)), false))

        assertEquals(LoadFailure.MissingVersionName, failure)
    }

    @Test
    fun `rejects an unsigned extension`() {
        val failure = failureOf(loader.load(extensionPackage(signers = emptyList()), isInstalledByApp = true))

        assertEquals(LoadFailure.NotSigned, failure)
    }

    @Test
    fun `returns Untrusted and loads no class for an untrusted signature`() {
        val result = loader.load(extensionPackage(signers = listOf("aa")), isInstalledByApp = false)

        val untrusted = assertInstanceOf(ExtensionLoadResult.Untrusted::class.java, result).extension

        assertEquals(listOf("aa"), untrusted.signers)
        assertEquals(0, classLoaderRequests)
    }

    @Test
    fun `returns Untrusted when only some signers are trusted`() {
        trusted(extensionPackage(pkgName = "a.other", signers = listOf("aa")))
        val mixed = extensionPackage(signers = listOf("aa", "bb"))

        val result = loader.load(mixed, isInstalledByApp = false)

        assertInstanceOf(ExtensionLoadResult.Untrusted::class.java, result)
        assertEquals(0, classLoaderRequests)
    }

    @Test
    fun `loads when every signer is trusted`() {
        trusted(extensionPackage(pkgName = "a.one", signers = listOf("aa")))
        trusted(extensionPackage(pkgName = "b.two", signers = listOf("bb")))

        val result = loader.load(extensionPackage(signers = listOf("aa", "bb")), isInstalledByApp = false)

        assertInstanceOf(ExtensionLoadResult.Loaded::class.java, result)
    }

    @Test
    fun `rejects an NSFW extension unless NSFW sources are allowed`() {
        val extension = trusted(extensionPackage(metadata = extensionMetadata(isNsfw = true)))

        assertEquals(LoadFailure.NsfwNotAllowed, failureOf(loader.load(extension, false)))

        isNsfwAllowed = true

        assertInstanceOf(ExtensionLoadResult.Loaded::class.java, loader.load(extension, false))
    }

    @Test
    fun `reports a missing source class`() {
        val extension = trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = null)))

        assertEquals(LoadFailure.MissingSourceClass, failureOf(loader.load(extension, false)))
    }

    @Test
    fun `reports a class that does not exist`() {
        val extension = trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = ".Missing")))

        val failure = failureOf(loader.load(extension, false))

        assertEquals(
            "$TEST_PACKAGE.Missing",
            assertInstanceOf(LoadFailure.SourceClassFailed::class.java, failure).className,
        )
    }

    @Test
    fun `reports a class that is not a source`() {
        val extension =
            trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = ".TestExtensionSources\$NotASource")))

        assertInstanceOf(LoadFailure.UnknownSourceType::class.java, failureOf(loader.load(extension, false)))
    }

    @Test
    fun `reports an exception thrown by an extension factory`() {
        val extension =
            trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = ".TestExtensionSources\$Broken")))

        val failure = failureOf(loader.load(extension, false))

        assertEquals(
            "factory failed",
            assertInstanceOf(LoadFailure.SourceClassFailed::class.java, failure).cause.message,
        )
    }

    @Test
    fun `reports a checked exception thrown by an extension factory`() {
        val extension =
            trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = ".TestExtensionSources\$IoFactory")))

        val failure = failureOf(loader.load(extension, false))

        assertInstanceOf(
            IOException::class.java,
            assertInstanceOf(LoadFailure.SourceClassFailed::class.java, failure).cause,
        )
    }

    @Test
    fun `reports a source whose language cannot be read`() {
        val extension =
            trusted(
                extensionPackage(metadata = extensionMetadata(sourceClasses = ".TestExtensionSources\$BrokenLanguage")),
            )

        val failure = failureOf(loader.load(extension, false))

        assertEquals(
            "$TEST_PACKAGE.TestExtensionSources\$BrokenLanguage",
            assertInstanceOf(LoadFailure.SourceClassFailed::class.java, failure).className,
        )
    }

    @ParameterizedTest
    @ValueSource(strings = ["Unfinished", "BrokenId"])
    fun `reports unfinished code and a source whose id cannot be read`(name: String) {
        val extension =
            trusted(extensionPackage(metadata = extensionMetadata(sourceClasses = ".TestExtensionSources\$$name")))

        val failure = failureOf(loader.load(extension, false))

        assertEquals(
            "$TEST_PACKAGE.TestExtensionSources\$$name",
            assertInstanceOf(LoadFailure.SourceClassFailed::class.java, failure).className,
        )
    }

    @Test
    fun `loadAll applies a signer learned from a later extension to an earlier one`() =
        runTest {
            val metadata = extensionMetadata(sourceClasses = "$TEST_PACKAGE.TestExtensionSources\$Catalogue")
            val earlier = extensionPackage(pkgName = "a.earlier", signers = listOf("aa"), metadata = metadata)
            val later = extensionPackage(pkgName = "b.later", signers = listOf("aa"), metadata = metadata)

            store.trust(later.pkgName, later.versionCode, later.signers)

            val results =
                loader.loadAll(
                    extensions = listOf(earlier, later),
                    isInstalledByApp = { false },
                    dispatcher = StandardTestDispatcher(testScheduler),
                )

            assertTrue(results.all { it is ExtensionLoadResult.Loaded })
            assertFalse(results.isEmpty())
        }

    @Test
    fun `the supported library range covers J2K and tachiyomix`() {
        assertEquals(1.3, ExtensionLoader.LIB_VERSION_MIN)
        assertEquals(1.7, ExtensionLoader.LIB_VERSION_MAX)
    }
}
