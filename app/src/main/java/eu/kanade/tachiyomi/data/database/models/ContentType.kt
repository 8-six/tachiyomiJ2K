package eu.kanade.tachiyomi.data.database.models

// 8SIX -->

/**
 * What an entry is read as. Stored in `mangas.content_type` and `categories.content_type`: the library shows manga
 * and novels in separate tabs, each with its own categories.
 */
object ContentType {
    /** Pages of images: manga, manhwa, comics. The default for every existing entry. */
    const val MANGA = 0

    /** Text read in the novel reader: LNReader plugin entries and local EPUB books. */
    const val NOVEL = 1

    fun isValid(type: Int) = type == MANGA || type == NOVEL

    /** Unknown values (a newer backup, a damaged row) read as manga, the type every reader handles. */
    fun sanitize(type: Int) = if (isValid(type)) type else MANGA
}

val Manga.isNovel: Boolean get() = contentType == ContentType.NOVEL

/** The categories of one content type: manga and novels each have their own. */
fun <T : Category> List<T>.ofType(contentType: Int): List<T> = filter { it.contentType == contentType }
// 8SIX <--
