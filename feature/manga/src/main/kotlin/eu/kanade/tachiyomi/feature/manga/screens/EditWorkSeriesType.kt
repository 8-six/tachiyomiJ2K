package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.domain.library.PublicationStatus
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.changesType
import eu.kanade.tachiyomi.feature.manga.state.withSeriesType

/** The status beside J2K's series type. A novel has no series type: it decides the manga reader's reading mode. */
@Composable
internal fun StatusAndTypeRow(
    state: WorkEditState,
    form: WorkEditForm,
) {
    Row(
        modifier = Modifier.height(IntrinsicSize.Max),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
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
            modifier = Modifier.weight(1f).fillMaxHeight(),
        )

        if (state.kind == MediaKind.MANGA) {
            SeriesTypeRow(state = state, form = form, modifier = Modifier.weight(1f).fillMaxHeight())
        }
    }
}

// Read from the tags: picking another one swaps the tag that says it.
@Composable
private fun SeriesTypeRow(
    state: WorkEditState,
    form: WorkEditForm,
    modifier: Modifier = Modifier,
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
        modifier = modifier,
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
