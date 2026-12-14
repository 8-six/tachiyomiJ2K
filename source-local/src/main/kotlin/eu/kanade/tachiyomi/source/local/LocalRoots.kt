package eu.kanade.tachiyomi.source.local

import java.io.File

/** The folders that hold the local library, in priority order: a title in two roots is read from the first. */
fun interface LocalRoots {
    fun directories(): List<File>
}

/** Existing folders of one title, one per root. The url is checked so it cannot leave a root. */
internal fun LocalRoots.mangaDirectories(url: String): List<File> =
    directories().mapNotNull { root -> root.resolveInside(url)?.takeIf { it.isDirectory } }

internal fun LocalRoots.children(url: String): List<File> =
    directories().flatMap { root ->
        root
            .resolveInside(url)
            ?.takeIf { it.isDirectory }
            ?.listInside(root)
            .orEmpty()
    }

internal fun LocalRoots.titleDirectories(): List<File> =
    directories().flatMap { root -> root.listInside(root).filter { it.isDirectory && !it.name.startsWith('.') } }
