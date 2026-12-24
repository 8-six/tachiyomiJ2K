package eu.kanade.tachiyomi.core.download

/**
 * The entries among [names] that are [chapter]'s download: the first of its folder names that is there, as J2K. A
 * later one is the bare title, which another group's download of the same chapter may hold.
 */
internal fun DownloadLayout.storedNames(
    names: Set<String>,
    chapter: DownloadChapter,
): Set<String> =
    validChapterDirNames(chapter)
        .map { name -> setOf(name.lowercase(), "$name${DownloadLayout.CBZ_SUFFIX}".lowercase()) }
        .firstOrNull { stored -> stored.any { name -> name in names } }
        .orEmpty()
        .intersect(names)
