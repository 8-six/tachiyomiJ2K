package eu.kanade.tachiyomi.feature.manga.screens

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterDownload
import eu.kanade.tachiyomi.feature.manga.state.EntryChapterRow
import eu.kanade.tachiyomi.feature.manga.state.EntryDownloadStatus
import eu.kanade.tachiyomi.feature.manga.state.EntryReadingTarget
import eu.kanade.tachiyomi.feature.manga.state.EntryUiState

private const val COUNT = 48
private const val READ_UP_TO = 40
private val Scanlators = listOf("Kodansha Comics", "Ao Scans & Friends", "Official")

/** A long list as a source gives it: dates, scanlators, read, saved and bookmarked chapters. */
internal fun manyChapters(): List<EntryChapterRow> =
    (COUNT downTo 1).map { number ->
        EntryChapterRow(
            path = "/$number",
            title =
                if (number % 5 ==
                    0
                ) {
                    "Chapter $number: The colour nobody else in the room could see"
                } else {
                    "Chapter $number"
                },
            isRead = number <= READ_UP_TO,
            position = if (number == READ_UP_TO + 1) 7L else 0L,
            isBookmarked = number == COUNT - 2,
            scanlator = Scanlators[number % Scanlators.size],
            uploadDate = "${COUNT - number + 1} days ago",
            download =
                when (number) {
                    COUNT - 1 -> EntryChapterDownload(status = EntryDownloadStatus.DOWNLOADED)
                    COUNT - 2 -> EntryChapterDownload(status = EntryDownloadStatus.DOWNLOADING, progress = 0.4f)
                    else -> EntryChapterDownload(status = EntryDownloadStatus.NOT_DOWNLOADED)
                },
        )
    }

/** A library work as the page usually looks. */
internal fun fullPage(kind: MediaKind = MediaKind.MANGA): EntryUiState =
    headerState(header = sampleHeader(description = PAGE_DESCRIPTION)).copy(
        title = "Blue Period: The Long Road from an Empty Classroom to the Arts",
        kind = kind,
        chapters = manyChapters(),
        readingTarget = EntryReadingTarget(chapterPath = "/41", number = "41", isResume = true),
    )

private const val PAGE_DESCRIPTION =
    "Yatora is a popular high school student who gets good grades but feels empty inside. One day a painting in the " +
        "art room catches his eye, and he finds a world he never knew. He decides to aim for the hardest art " +
        "university in Japan, with only two years to learn what others spent their lives on."
