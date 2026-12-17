package eu.kanade.tachiyomi.source.local

import java.io.File

/** Copies of a fake picked folder's files, counted so tests can tell when an archive was copied to disk. */
class FakeTreeCache(
    private val directory: File,
) {
    val copied = mutableListOf<String>()

    fun copy(file: FakeTreeFile): File {
        copied += file.location
        val target = File(directory, "${copied.size}-${file.name}")

        file.staged.copyTo(target, overwrite = true)

        return target
    }
}
