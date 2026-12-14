package eu.kanade.tachiyomi.extension

import eu.kanade.tachiyomi.extension.ExtensionIndexDto.Store
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreContact
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreExtension
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreExtensionList
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreResources
import eu.kanade.tachiyomi.extension.ExtensionIndexDto.StoreSource
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.encodeToByteArray
import kotlinx.serialization.protobuf.ProtoBuf
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPOutputStream

@OptIn(ExperimentalSerializationApi::class)
class ExtensionIndexParserTest {
    private val parser = ExtensionIndexParser()

    private val legacyIndex =
        listOf(
            """{"name":"Tachiyomi: Old","pkg":"eu.kanade.tachiyomi.extension.en.old","apk":"old-v1.5.3.apk",""" +
                """"lang":"en","code":3,"version":"1.5.3","nsfw":1,""" +
                """"sources":[{"name":"Old","lang":"en","id":"42","baseUrl":"https://old.example"}]}""",
            """{"name":"Future","pkg":"eu.kanade.tachiyomi.extension.en.future","apk":"f.apk","lang":"en",""" +
                """"code":1,"version":"1.9.1","nsfw":0,"sources":[]}""",
            """{"name":"Broken","pkg":"eu.kanade.tachiyomi.extension.en.broken","apk":"b.apk","lang":"en",""" +
                """"code":1,"version":"x","nsfw":0}""",
        ).joinToString(prefix = "[", postfix = "]", separator = ",").encodeToByteArray()

    private fun gzip(bytes: ByteArray): ByteArray {
        val out = ByteArrayOutputStream()

        GZIPOutputStream(out).use { it.write(bytes) }

        return out.toByteArray()
    }

    private fun storeExtension(
        pkg: String = "eu.kanade.tachiyomi.extension.en.demo",
        lib: String = "1.6",
        code: Long = 7,
        warning: StoreExtension.ContentWarning = StoreExtension.ContentWarning.SAFE,
        languages: List<String> = listOf("en"),
    ) = StoreExtension(
        name = "Tachiyomi: Demo",
        packageName = pkg,
        resources = StoreResources(apkUrl = "https://cdn.example/demo.apk", iconUrl = "https://cdn.example/demo.png"),
        extensionLib = lib,
        versionCode = code,
        versionName = "$lib.$code",
        contentWarning = warning,
        sources =
            languages.mapIndexed { index, lang ->
                StoreSource(id = 100L + index, name = "Demo", language = lang, homeUrl = "https://demo.example")
            },
    )

    private fun store(
        extensions: List<StoreExtension>,
        name: String = "Demo repo",
        website: String = "https://repo.example",
        discord: String? = null,
    ): ByteArray =
        ProtoBuf.encodeToByteArray(
            Store(
                name = name,
                contact = StoreContact(website = website, discord = discord),
                extensionList = StoreExtensionList(extensions),
            ),
        )

    @Test
    fun `a legacy index yields the extensions inside the supported lib range`() {
        val index = parser.parse(legacyIndex, "https://repo.example/index.min.json") as ExtensionIndex.Entries
        val old = index.extensions.single()
        val oldSource = AvailableSource(name = "Old", id = 42L, lang = "en", baseUrl = "https://old.example")

        assertEquals("Old", old.name)
        assertEquals(1.5, old.libVersion, 0.0)
        assertTrue(old.isNsfw)
        assertEquals("https://repo.example/icon/eu.kanade.tachiyomi.extension.en.old.png", old.iconUrl)
        assertEquals("https://repo.example/apk/old-v1.5.3.apk", old.apkUrl)
        assertEquals(listOf(oldSource), old.sources)
        assertNull(index.metadata)
    }

    @Test
    fun `a legacy index served under another file name is rejected`() {
        assertThrows(ExtensionIndexException::class.java) {
            parser.parse(legacyIndex, "https://repo.example/other.json")
        }
    }

    @Test
    fun `a repo json yields the index_v2 address and its metadata`() {
        val repoJson =
            """{"index_v2":"https://repo.example/index.pb","meta":{"name":"Demo","website":"https://repo.example"}}"""
        val bytes = repoJson.encodeToByteArray()

        val pointer = parser.parse(bytes, "https://repo.example/repo.json") as ExtensionIndex.Pointer

        assertEquals("https://repo.example/index.pb", pointer.indexUrl)
        assertEquals(RepoMetadata(name = "Demo", website = "https://repo.example"), pointer.metadata)
    }

    @Test
    fun `a repo json without index_v2 is rejected`() {
        val bytes = """{"meta":{"name":"a","website":"b"}}""".encodeToByteArray()

        assertThrows(ExtensionIndexException::class.java) {
            parser.parse(bytes, "https://repo.example/repo.json")
        }
    }

    @Test
    fun `a protobuf store yields extensions with absolute resources and the repository metadata`() {
        val mixed = storeExtension(warning = StoreExtension.ContentWarning.MIXED)
        val bytes = store(listOf(mixed), discord = "https://discord.example")

        val index = parser.parse(bytes, "https://repo.example/index.pb") as ExtensionIndex.Entries
        val demo = index.extensions.single()
        val metadata =
            RepoMetadata(name = "Demo repo", website = "https://repo.example", discordUrl = "https://discord.example")

        assertEquals("Demo", demo.name)
        assertEquals("en", demo.lang)
        assertTrue(demo.isNsfw)
        assertEquals("https://cdn.example/demo.apk", demo.apkUrl)
        assertEquals("https://repo.example/index.pb", demo.repoUrl)
        assertEquals(metadata, index.metadata)
    }

    @Test
    fun `an extension with several source languages is listed as all`() {
        val bytes = store(listOf(storeExtension(languages = listOf("en", "pt"))))

        val index = parser.parse(bytes, "https://repo.example/index.pb") as ExtensionIndex.Entries

        assertEquals("all", index.extensions.single().lang)
    }

    @Test
    fun `a store outside the lib range or with a bad lib is skipped`() {
        val libs = listOf("1.2", "2.0", "abc", "1.7")
        val bytes = store(libs.map { storeExtension(lib = it) })

        val index = parser.parse(bytes, "https://repo.example/index.pb") as ExtensionIndex.Entries

        assertEquals(listOf(1.7), index.extensions.map { it.libVersion })
    }

    @Test
    fun `a store that leaves its name blank takes the fallback metadata from repo json`() {
        val bytes = store(emptyList(), name = "", website = "")
        val fallback = RepoMetadata(name = "From pointer", website = "https://pointer.example")

        val index = parser.parse(bytes, "https://repo.example/index.pb", fallback) as ExtensionIndex.Entries

        assertEquals(fallback, index.metadata)
    }

    @Test
    fun `a gzip compressed index is read like a plain one`() {
        val bytes = gzip(store(listOf(storeExtension())))

        val index = parser.parse(bytes, "https://repo.example/index.pb") as ExtensionIndex.Entries

        assertEquals(1, index.extensions.size)
    }

    @Test
    fun `broken gzip data is rejected with an index error`() {
        val broken = byteArrayOf(0x1F, 0x8B.toByte(), 8, 0, 0, 0, 0, 0, 0, 0, 1, 2, 3)

        assertThrows(ExtensionIndexException::class.java) {
            parser.parse(broken, "https://repo.example/index.pb")
        }
    }

    @Test
    fun `random bytes are rejected with an index error instead of another exception`() {
        assertThrows(ExtensionIndexException::class.java) {
            parser.parse(byteArrayOf(0x7F, 0x01, 0x02, 0x03), "https://repo.example/index.pb")
        }
    }

    @Test
    fun `an empty body is rejected with an index error`() {
        assertThrows(ExtensionIndexException::class.java) {
            parser.parse(ByteArray(0), "https://repo.example/index.pb")
        }
    }
}
