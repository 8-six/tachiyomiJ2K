package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.changesType
import eu.kanade.tachiyomi.feature.manga.state.withSeriesType

@Composable
internal fun StatusRow(
    state: WorkEditState,
    form: WorkEditForm,
) {
    ChoiceRow(
        name = stringResource(R.string.entry_edit_status),
        choice =
            RowChoice(
                labels = PublicationStatus.entries.map { status -> stringResource(status.label) },
                selected = statusOf(form.status).ordinal,
                source = statusOf(state.source.status).ordinal,
            ),
        onSelect = { index -> form.status = index },
    )
}

/**
 * J2K's series type, read from the tags: picking another one swaps the tag that says it. A novel has none, as it
 * decides the manga reader's reading mode.
 */
@Composable
internal fun SeriesTypeRow(
    state: WorkEditState,
    form: WorkEditForm,
) {
    val type = SeriesTypeClassifier.classify(form.genres, state.sourceName)
    val isResetting = state.current.changesType(genres = form.genres, sourceName = state.sourceName)

    ChoiceRow(
        name = stringResource(R.string.entry_edit_series_type),
        choice =
            RowChoice(
                labels = SeriesType.entries.map { option -> stringResource(option.label) },
                selected = type.ordinal,
                note = stringResource(R.string.entry_edit_series_type_resets).takeIf { isResetting },
            ),
        onSelect = { index ->
            val picked = SeriesType.entries[index]

            if (picked != type) form.genres = form.genres.withSeriesType(picked)
        },
    )
}

private val SeriesType.label: Int
    get() =
        when (this) {
            SeriesType.MANGA -> R.string.entry_edit_type_manga
            SeriesType.MANHWA -> R.string.entry_edit_type_manhwa
            SeriesType.MANHUA -> R.string.entry_edit_type_manhua
            SeriesType.COMIC -> R.string.entry_edit_type_comic
            SeriesType.WEBTOON -> R.string.entry_edit_type_webtoon
        }
