package eu.kanade.tachiyomi.data.extension

import eu.kanade.tachiyomi.core.data.migration.MigrationLibraryWork
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.core.domain.WorkKey
import eu.kanade.tachiyomi.extension.AvailableExtension
import eu.kanade.tachiyomi.extension.AvailableSource
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MissingSourceMapperTest {
    @Test
    fun `works without a source are grouped by the one they came from`() {
        val missing =
            sources(
                work(source = 1, path = "/a", savedName = "Maré Scans"),
                work(source = 1, path = "/b"),
                work(source = 2, path = "/c", kind = MediaKind.NOVEL),
                work(source = 3, path = "/d", sourceName = "Installed"),
            )

        assertEquals(listOf("Maré Scans", "2"), missing.map { source -> source.name })
        assertEquals(listOf(listOf("/a", "/b"), listOf("/c")), missing.map { it.works.map { key -> key.path } })
        assertEquals(listOf(ExtensionKind.MANGA, ExtensionKind.NOVEL), missing.map { source -> source.kind })
    }

    @Test
    fun `a store that offers the source gives its name, icon and rating`() {
        val source = sources(work(source = 1, path = "/a"), available = listOf(offer(source = 1))).single()

        assertEquals("Offered", source.name)
        assertEquals("icon.png", source.iconUrl)
        assertTrue(source.isNsfw)
    }

    @Test
    fun `a source whose extension waits for trust is not missing`() {
        val missing =
            sources(
                work(source = 1, path = "/a"),
                available = listOf(offer(source = 1)),
                blocked = setOf("offered"),
            )

        assertTrue(missing.isEmpty())
    }

    private fun sources(
        vararg works: MigrationLibraryWork,
        available: List<AvailableExtension> = emptyList(),
        blocked: Set<String> = emptySet(),
    ) = MissingSourceMapper.sources(works = works.toList(), available = available, blockedPackages = blocked)

    private fun work(
        source: Long,
        path: String,
        kind: MediaKind = MediaKind.MANGA,
        sourceName: String? = null,
        savedName: String? = null,
    ) = MigrationLibraryWork(
        key = WorkKey(sourceId = source, path = path),
        title = path,
        kind = kind,
        sourceName = sourceName,
        savedSourceName = savedName,
    )

    private fun offer(source: Long) =
        AvailableExtension(
            name = "Offered",
            pkgName = "offered",
            versionName = "1",
            versionCode = 1,
            libVersion = 1.5,
            lang = "en",
            isNsfw = true,
            apkName = "x.apk",
            iconUrl = "icon.png",
            sources = listOf(AvailableSource(id = source, name = "Offered", lang = "en", baseUrl = "")),
            repoUrl = "https://a.example",
        )
}
