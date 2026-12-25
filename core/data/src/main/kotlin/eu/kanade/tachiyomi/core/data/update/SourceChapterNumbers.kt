package eu.kanade.tachiyomi.core.data.update

import eu.kanade.tachiyomi.domain.chapter.ChapterNumberRecognition
import eu.kanade.tachiyomi.domain.library.update.SourceChapter

/** Numbers the chapters whose source sent none from their names. A negative number is a source's word for "none". */
internal fun List<SourceChapter>.numbered(workTitle: String): List<SourceChapter> =
    map { chapter ->
        if (chapter.chapterNumber != null) {
            chapter
        } else {
            chapter.copy(
                chapterNumber =
                    ChapterNumberRecognition.recognize(chapterName = chapter.title, workTitle = workTitle),
            )
        }
    }
