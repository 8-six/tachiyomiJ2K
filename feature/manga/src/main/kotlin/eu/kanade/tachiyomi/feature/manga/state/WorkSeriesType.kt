package eu.kanade.tachiyomi.feature.manga.state

import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier

/** J2K's series type change: the tags that said a type give way to the one that says [type]. */
fun List<String>.withSeriesType(type: SeriesType): List<String> =
    filterNot(SeriesTypeClassifier::isSeriesTag) + SeriesTypeClassifier.tagOf(type)

/** Whether [genres] make the work another type than these fields do, which resets its reading mode in J2K. */
fun WorkEditFields.changesType(
    genres: List<String>,
    sourceName: String?,
): Boolean = SeriesTypeClassifier.classify(this.genres, sourceName) != SeriesTypeClassifier.classify(genres, sourceName)
