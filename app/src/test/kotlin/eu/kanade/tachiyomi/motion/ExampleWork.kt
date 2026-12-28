package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.core.domain.MediaKind

/**
 * A made-up series. The library is seeded with it and [ExampleSource] serves it, so both tell the same story.
 *
 * Its newest chapter is number [chapters], out [lastRelease] days ago and one more every [interval] days before.
 */
internal data class ExampleWork(
    val number: Int,
    val title: String,
    val author: String,
    val genres: List<String>,
    val chapters: Int,
    val read: Int = 0,
    val interval: Long = 7,
    val lastRelease: Long = 0,
    val sameDay: Int = 1,
    val kind: MediaKind = MediaKind.MANGA,
    val category: String? = null,
    val isFavorite: Boolean = true,
) {
    val path: String = "/work/$number"
    val sourceId: Long = if (kind == MediaKind.NOVEL) ExampleNovelSource.ID else ExampleMangaSource.ID

    val description: String =
        "Quando a maré recua mais do que devia, o que ficou no fundo volta a falar. $title acompanha quem escuta " +
            "primeiro, e o preço de responder.\n\nUma história em volumes curtos, com um mistério novo a cada porto " +
            "e um que nenhum porto explica."
}

/** The chapters, the newest first, as a source lists them. */
internal fun ExampleWork.chapterList(): List<ExampleChapter> =
    List(chapters) { index ->
        val daysAgo = lastRelease + (index - sameDay + 1).coerceAtLeast(0) * interval

        ExampleChapter(
            number = chapters - index,
            title = "Capítulo ${chapters - index}: ${CHAPTER_NAMES[(chapters - index) % CHAPTER_NAMES.size]}",
            releasedAt = momentOf(daysAgo = daysAgo, hour = 9, minute = 59 - index % 60),
        )
    }

private val CHAPTER_NAMES =
    listOf(
        "A resposta do rio",
        "Quatro toques",
        "Sal grosso",
        "Ressaca",
        "Remetente",
        "Fermento",
        "Luz de popa",
        "O que a água devolve",
        "Nó de marinheiro",
        "Maré morta",
    )
