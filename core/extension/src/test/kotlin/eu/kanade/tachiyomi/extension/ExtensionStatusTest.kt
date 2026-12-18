package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.source.Source
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ExtensionStatusTest {
    private fun installed(
        pkg: String,
        code: Long = 5,
        lib: Double = 1.5,
        sources: List<Source> = emptyList(),
    ) = LoadedExtension(
        name = "Demo",
        pkgName = pkg,
        versionName = "1",
        versionCode = code,
        libVersion = lib,
        lang = "en",
        isNsfw = false,
        sources = sources,
        factoryClass = null,
        isShared = true,
    )

    private fun available(
        pkg: String,
        code: Long = 5,
        lib: Double = 1.5,
        repo: String = "https://a.example/index.pb",
        sources: List<AvailableSource> = emptyList(),
    ) = AvailableExtension(
        name = "Demo",
        pkgName = pkg,
        versionName = "1",
        versionCode = code,
        libVersion = lib,
        lang = "en",
        isNsfw = false,
        apkName = "x.apk",
        iconUrl = "x.png",
        sources = sources,
        repoUrl = repo,
    )

    @Test
    fun `the newest copy of a package wins and a tie keeps the first repository`() {
        val offered =
            listOf(
                available("p", code = 3, repo = "first"),
                available("p", code = 9, repo = "second"),
                available("p", code = 9, repo = "third"),
            )

        val newest = offered.newestPerPackage().single()

        assertEquals(9, newest.versionCode)
        assertEquals("second", newest.repoUrl)
    }

    @Test
    fun `a higher version code or lib version is an update and an equal one is not`() {
        assertTrue(available("p", code = 6).isUpdateFor(5, 1.5))
        assertTrue(available("p", lib = 1.6).isUpdateFor(5, 1.5))
        assertFalse(available("p").isUpdateFor(5, 1.5))
        assertFalse(available("p", code = 4, lib = 1.4).isUpdateFor(5, 1.5))
    }

    @Test
    fun `statuses mark updates and obsolete extensions and carry the repository`() {
        val statuses =
            statusesOf(
                installed = listOf(installed("old"), installed("gone"), installed("same")),
                available = listOf(available("old", code = 6, repo = "r1"), available("same", repo = "r2")),
            )

        assertEquals(ExtensionStatus(hasUpdate = true, isObsolete = false, repoUrl = "r1"), statuses.getValue("old"))
        assertEquals(ExtensionStatus(hasUpdate = false, isObsolete = true, repoUrl = null), statuses.getValue("gone"))
        assertEquals(ExtensionStatus(hasUpdate = false, isObsolete = false, repoUrl = "r2"), statuses.getValue("same"))
    }

    @Test
    fun `an extension that reappears in a repository is no longer obsolete`() {
        val statuses = statusesOf(listOf(installed("back")), listOf(available("back")))

        assertFalse(statuses.getValue("back").isObsolete)
    }

    @Test
    fun `an empty repository list yields no statuses so a failed fetch marks nothing obsolete`() {
        assertTrue(statusesOf(listOf(installed("p")), emptyList()).isEmpty())
    }

    @Test
    fun `source stubs come from the newest copy of each package`() {
        val stale = AvailableSource(name = "Old", id = 1L, lang = "en", baseUrl = "")
        val fresh = AvailableSource(name = "New", id = 1L, lang = "en", baseUrl = "")
        val offered =
            listOf(available("p", code = 1, sources = listOf(stale)), available("p", code = 2, sources = listOf(fresh)))

        assertEquals(fresh, offered.sourceStubs().getValue(1L))
    }

    @Test
    fun `obsolete source ids are the sources of installed extensions no repository offers`() {
        val orphaned = TestExtensionSources.Catalogue()
        val offered = TestExtensionSources.Spanish()
        val extensions =
            listOf(installed("gone", sources = listOf(orphaned)), installed("kept", sources = listOf(offered)))
        val statuses = statusesOf(installed = extensions, available = listOf(available("kept")))

        assertEquals(setOf(orphaned.id), obsoleteSourceIds(extensions, statuses))
        assertTrue(obsoleteSourceIds(extensions, statuses = emptyMap()).isEmpty())
    }
}
