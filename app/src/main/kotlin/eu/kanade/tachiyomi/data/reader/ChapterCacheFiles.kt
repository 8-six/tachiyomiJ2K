package eu.kanade.tachiyomi.data.reader

import java.io.File
import java.io.IOException

/**
 * The reader's on-disk chapter cache under [roots]: what J2K's Clear chapter cache empties. Downloads and their
 * prefetch folder live elsewhere and are never in [roots].
 */
internal class ChapterCacheFiles(
    private val roots: List<File>,
) {
    fun size(): Long = files().sumOf { file -> file.length() }

    /** Deletes every cached file and returns how many went; the empty folders stay for the reader to reuse. */
    fun clear(): Int {
        val files = files()
        val deleted = files.count { file -> file.delete() }

        roots.forEach { root ->
            root.walkBottomUp().filter { dir -> dir != root && dir.isDirectory }.forEach { dir -> dir.delete() }
        }

        if (deleted < files.size) throw IOException("Could not delete ${files.size - deleted} cached files")

        return deleted
    }

    private fun files(): List<File> = roots.flatMap { root -> root.walkTopDown().filter { file -> file.isFile } }
}
