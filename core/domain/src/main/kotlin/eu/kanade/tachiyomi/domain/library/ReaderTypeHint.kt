package eu.kanade.tachiyomi.domain.library

import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier.MANHUA
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier.WEBTOON
import java.util.Locale

/** What a series' tags and source say about how to read it; [NONE] leaves it to the reader's default. */
enum class ReaderTypeHint {
    LONG_STRIP,
    LEFT_TO_RIGHT,
    NONE,
}

/**
 * J2K's `defaultReaderType`, which differs from [SeriesTypeClassifier.classify]: how a series of [tags] from
 * [sourceName] is best read when the reader never opened it.
 */
fun readerTypeHint(
    tags: List<String>,
    sourceName: String?,
): ReaderTypeHint {
    val normalizedTags = tags.map { tag -> tag.trim().lowercase(Locale.ROOT) }
    val source = sourceName.orEmpty()

    return when {
        isLongStrip(tags = normalizedTags, source = source) -> ReaderTypeHint.LONG_STRIP
        isLeftToRight(tags = normalizedTags, source = source) -> ReaderTypeHint.LEFT_TO_RIGHT
        else -> ReaderTypeHint.NONE
    }
}

private fun isLongStrip(
    tags: List<String>,
    source: String,
): Boolean {
    val isTagged = tags.any { tag -> SeriesTypeClassifier.isManhwaTag(tag) || tag.contains(WEBTOON) }
    val hasWesternTag =
        tags.any { tag -> SeriesTypeClassifier.isManhuaTag(tag) || SeriesTypeClassifier.isComicTag(tag) }

    val isFromStripSource = SeriesTypeClassifier.isWebtoonSource(source) && !hasWesternTag

    return isTagged || isFromStripSource
}

private fun isLeftToRight(
    tags: List<String>,
    source: String,
): Boolean {
    val isTagged =
        tags.any { tag -> tag == "chinese" || tag == MANHUA || tag == "comic" || tag.startsWith("english") }

    val isComicOnly = SeriesTypeClassifier.isComicSource(source) && !source.contains("tapas", ignoreCase = true)
    val isWesternSource = isComicOnly || source.contains(MANHUA, ignoreCase = true)
    val isUntaggedWestern = isWesternSource && tags.none(SeriesTypeClassifier::isMangaTag)

    return isTagged || isUntaggedWestern
}
