@file:Suppress(
    "BooleanPropertyNaming",
    "CascadingCallWrapping",
    "LongParameterList",
    "MissingUseCall",
    "NamedArguments",
    "ReplaceSafeCallChainWithRun",
    "StringShouldBeRawString",
    "TrimMultilineRawString",
    "UnnamedParameterUse",
    "UseDataClass",
    "MaxLineLength",
) // Fixtures favor short positional calls and literal archive text over detekt style rules; streams are test-local.

package eu.kanade.tachiyomi.source.local

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.io.File
import java.nio.file.Files

class LocalPathsTest {
    @Test
    fun `parent segments and absolute paths are refused`() {
        listOf("", "..", "../x", "a/../../x", "/etc", "\\x", "a\\..\\x", "C:/x", "a\u0000b").forEach {
            assertFalse(isSafeRelativePath(it), it)
        }
    }

    @Test
    fun `plain relative paths are accepted`() {
        listOf("a", "a/b.cbz", "Vol #1.cbz", "..hidden", "a..b").forEach {
            assertTrue(isSafeRelativePath(it), it)
        }
    }

    @Test
    fun `a path inside the root resolves`(
        @TempDir root: File,
    ) {
        File(root, "title").mkdirs()

        assertEquals(File(root, "title"), root.resolveInside("title"))
    }

    @Test
    fun `a path that leaves the root does not resolve`(
        @TempDir root: File,
    ) {
        assertNull(root.resolveInside("../outside"))
    }

    @Test
    fun `a symlink to a folder outside the root does not resolve and is not listed`(
        @TempDir root: File,
        @TempDir outside: File,
    ) {
        Files.createSymbolicLink(File(root, "link").toPath(), outside.toPath())
        File(root, "real").mkdirs()

        assertNull(root.resolveInside("link"))
        assertEquals(listOf("real"), root.listInside().map { it.name })
    }

    @Test
    fun `a very long name resolves to nothing without throwing`(
        @TempDir root: File,
    ) {
        val name = "a".repeat(5000)

        assertNull(LocalRoots { listOf(root) }.resolveChapter("T/$name.cbz"))
        assertEquals(emptyList<File>(), LocalRoots { listOf(root) }.mangaDirectories(name))
    }

    @Test
    fun `a symlink inside the root is kept`(
        @TempDir root: File,
    ) {
        File(root, "real").mkdirs()
        Files.createSymbolicLink(File(root, "alias").toPath(), File(root, "real").toPath())

        assertEquals(listOf("alias", "real"), root.listInside().map { it.name })
    }
}
