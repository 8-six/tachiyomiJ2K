package eu.kanade.tachiyomi.source.local

import java.io.File

/**
 * The folders that hold the local library, in priority order: a title in two roots is read from the first.
 *
 * [trees] are read first and only read. [directories] are on disk and also take the covers and details the
 * source writes, so they are the fallback and the place for what a picked folder cannot store.
 */
fun interface LocalRoots {
    fun directories(): List<File>

    /** Folders picked with the system file picker. */
    fun trees(): List<LocalFile> = emptyList()
}

/** Every root, picked folders first. */
internal fun LocalRoots.readRoots(): List<LocalFile> = trees() + directories().map { DiskFile(it) }

/** Existing folders of one title on disk, one per root. The url is checked so it cannot leave a root. */
internal fun LocalRoots.mangaDirectories(url: String): List<File> =
    directories().mapNotNull { root -> root.resolveInside(url)?.takeIf { it.isDirectory } }

/** Existing folders of one title in every root. */
internal fun LocalRoots.mangaFolders(url: String): List<LocalFile> =
    readRoots().mapNotNull { root -> root.resolveInside(url)?.takeIf { it.isDirectory } }

internal fun LocalRoots.children(url: String): List<LocalFile> = mangaFolders(url).flatMap { it.children() }

internal fun LocalRoots.titleDirectories(): List<LocalFile> =
    readRoots().flatMap { root -> root.children().filter { it.isDirectory && !it.name.startsWith('.') } }
