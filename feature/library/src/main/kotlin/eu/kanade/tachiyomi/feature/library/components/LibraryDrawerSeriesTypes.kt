package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.domain.library.LibraryFilter
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R

private val SeriesGap = 8.dp
private val SeriesEdge = 16.dp

/** J2K's series type filter: one type at a time, picked again to clear it. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun DrawerSeriesTypes(
    filter: LibraryFilter,
    onFilterChange: (LibraryFilter) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(horizontal = SeriesEdge).padding(bottom = SeriesGap),
        horizontalArrangement = Arrangement.spacedBy(SeriesGap),
    ) {
        SeriesType.entries.forEach { type ->
            val isPicked = filter.seriesType == type

            FilterChip(
                selected = isPicked,
                onClick = { onFilterChange(filter.copy(seriesType = type.takeUnless { isPicked })) },
                label = { Text(stringResource(seriesTypeLabel(type))) },
            )
        }
    }
}

private fun seriesTypeLabel(type: SeriesType): Int =
    when (type) {
        SeriesType.MANGA -> R.string.library_series_manga
        SeriesType.MANHWA -> R.string.library_series_manhwa
        SeriesType.MANHUA -> R.string.library_series_manhua
        SeriesType.COMIC -> R.string.library_series_comic
        SeriesType.WEBTOON -> R.string.library_series_webtoon
    }
