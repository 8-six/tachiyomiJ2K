// Real dispatchers: the plugin runs in QuickJS on its own thread, which virtual time cannot drive.
@file:Suppress("InjectDispatcher")

package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.extension.novel.NovelFixture
import eu.kanade.tachiyomi.source.Source
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assumptions.assumeTrue
import org.junit.jupiter.api.Test

class SourceRegistryTest {
    private val trust = ExtensionTrust(FakeTrustedExtensionStore())
    private val loader =
        ExtensionLoader(trust, { requireNotNull(SourceRegistryTest::class.java.classLoader) }, { false })

    private fun extensionSources(): List<Source> {
        val extension = extensionPackage().also { trust.trust(it) }

        return (loader.load(extension, isInstalledByApp = false) as ExtensionLoadResult.Loaded).extension.sources
    }

    private suspend fun firstTitle(source: Source): String =
        source
            .getPopularManga(1)
            .mangas
            .first()
            .title

    @Test
    fun `an extension source and a novel plugin answer the same Source calls`() =
        runTest {
            assumeTrue(NovelFixture.isAvailable("riwyat"), "Missing fixture riwyat")

            withContext(Dispatchers.Default) {
                NovelFixture.withFixture("riwyat", lang = "ar") { novel ->
                    val registry = SourceRegistry()

                    registry.replace(TEST_PACKAGE, extensionSources())
                    registry.replace("lnreader:riwyat", listOf(novel))

                    val titles = registry.sources.associate { source -> source.name to firstTitle(source) }

                    assertEquals(setOf("Catalogue", novel.name), titles.keys)
                    assertEquals("Popular", titles.getValue("Catalogue"))
                    assertSame(novel, registry.get(novel.id))
                }
            }
        }

    @Test
    fun `the first owner wins a duplicate id and keeps its place when it is replaced`() {
        val registry = SourceRegistry()
        val sources = extensionSources()
        val first = sources.first()

        registry.replace("one", listOf(first))
        registry.replace("two", sources)
        registry.replace("one", listOf(first))

        assertSame(first, registry.get(first.id))
        assertEquals(1 + sources.size, registry.sources.size)
    }

    @Test
    fun `an owner replaces and removes only its own sources`() {
        val registry = SourceRegistry()
        val first = extensionSources()

        registry.replace("one", first)
        registry.replace("two", first.take(1))
        registry.remove("one")

        assertEquals(1, registry.sources.size)

        registry.remove("two")

        assertNull(registry.get(first.first().id))
    }
}
