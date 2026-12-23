package eu.kanade.tachiyomi.domain.library

import java.util.Locale

object SeriesTypeClassifier {
    internal const val WEBTOON = "webtoon"
    internal const val MANHUA = "manhua"
    private const val MANHWA = "manhwa"

    private val COMIC_SOURCE_NAMES =
        listOf(
            "gunnerkrigg",
            "dilbert",
            "cyanide",
            "xkcd",
            "tapas",
            "ComicExtra",
            "Read Comics Online",
            "ReadComicOnline",
        )

    fun classify(
        tags: List<String>,
        sourceName: String?,
    ): SeriesType {
        val normalizedTags = tags.map { tag -> tag.trim().lowercase(Locale.ROOT) }
        val source = sourceName.orEmpty()
        val isWebtoonBySource =
            source.contains(WEBTOON, ignoreCase = true) &&
                normalizedTags.none(::isManhuaTag) &&
                normalizedTags.none(::isManhwaTag)

        return when {
            normalizedTags.any(::isMangaTag) -> {
                SeriesType.MANGA
            }

            normalizedTags.any(::isComicTag) || isComicSource(source) -> {
                SeriesType.COMIC
            }

            normalizedTags.any(::isWebtoonTag) || isWebtoonBySource -> {
                SeriesType.WEBTOON
            }

            normalizedTags.any(::isManhuaTag) || source.contains(MANHUA, ignoreCase = true) -> {
                SeriesType.MANHUA
            }

            normalizedTags.any(::isManhwaTag) || isWebtoonSource(source) -> {
                SeriesType.MANHWA
            }

            else -> {
                SeriesType.MANGA
            }
        }
    }

    /** Whether [tag] alone says the series type, which J2K's edit swaps when the type changes. */
    fun isSeriesTag(tag: String): Boolean {
        val normalized = tag.trim().lowercase(Locale.ROOT)

        return isMangaTag(normalized) ||
            isManhuaTag(normalized) ||
            isManhwaTag(normalized) ||
            isComicTag(normalized) ||
            isWebtoonTag(normalized)
    }

    /** The tag J2K adds to set [type]; [classify] reads it back as the same type. */
    fun tagOf(type: SeriesType): String =
        when (type) {
            SeriesType.MANGA -> "Manga"
            SeriesType.MANHWA -> "Manhwa"
            SeriesType.MANHUA -> "Manhua"
            SeriesType.COMIC -> "Comic"
            SeriesType.WEBTOON -> "Webtoon"
        }

    internal fun isMangaTag(tag: String): Boolean = tag in listOf("manga", "манга", "jp") || tag.startsWith("japanese")

    internal fun isManhuaTag(tag: String): Boolean =
        tag in listOf(MANHUA, "маньхуа", "cn", "hk", "zh-hans", "zh-hant") || tag.startsWith("chinese")

    internal fun isManhwaTag(tag: String): Boolean =
        tag in listOf("long strip", MANHWA, "манхва", "kr") || tag.startsWith("korean")

    internal fun isComicTag(tag: String): Boolean =
        tag in listOf("comic", "комикс", "en", "gb") || tag.startsWith("english")

    private fun isWebtoonTag(tag: String): Boolean = tag.startsWith(WEBTOON)

    internal fun isWebtoonSource(sourceName: String): Boolean =
        sourceName.contains(WEBTOON, ignoreCase = true) ||
            sourceName.contains(MANHWA, ignoreCase = true) ||
            sourceName.contains("toonily", ignoreCase = true)

    internal fun isComicSource(sourceName: String): Boolean =
        COMIC_SOURCE_NAMES.any { name -> sourceName.contains(name, ignoreCase = true) }
}
