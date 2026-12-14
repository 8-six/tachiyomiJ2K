package eu.kanade.tachiyomi.core.data

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import java.nio.file.Path

class FileKeyValueStorageTest {
    @Test
    fun `values persist across instances and can be removed`(
        @TempDir directory: Path,
    ) {
        val file = directory.resolve("preferences/store.kv")
        val first = FileKeyValueStorage(file)

        first.putString(key = "alpha", value = "one")
        first.putString(key = "beta", value = "two")
        first.putString(key = "alpha", value = "three")

        val second = FileKeyValueStorage(file)

        second.remove("beta")

        val third = FileKeyValueStorage(file)

        assertEquals("three", second.getString("alpha"))
        assertNull(second.getString("beta"))
        assertEquals("three", third.getString("alpha"))
        assertNull(third.getString("beta"))
    }

    @Test
    fun `keys and values with separators and unicode round trip`(
        @TempDir directory: Path,
    ) {
        val file = directory.resolve("store.kv")
        val storage = FileKeyValueStorage(file)
        val value = "line one\nline two = \u00e7\u00e3o"

        storage.putString(key = "key=with=separator", value = value)

        val reloaded = FileKeyValueStorage(file)

        assertEquals(value, reloaded.getString("key=with=separator"))
    }

    @Test
    fun `missing file starts empty`(
        @TempDir directory: Path,
    ) {
        val storage = FileKeyValueStorage(directory.resolve("missing/store.kv"))

        assertNull(storage.getString("anything"))
    }
}
