package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenu
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.domain.library.SeriesTypeClassifier
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.state.WorkEditState
import eu.kanade.tachiyomi.feature.manga.state.changesType
import eu.kanade.tachiyomi.feature.manga.state.withSeriesType

/** J2K's series type, read from the tags: picking another one swaps the tag that says it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun SeriesTypeField(
    state: WorkEditState,
    form: WorkEditForm,
) {
    var isExpanded by rememberSaveable { mutableStateOf(false) }
    val type = SeriesTypeClassifier.classify(form.genres, state.sourceName)
    val shown = stringResource(type.label)
    val field = remember(shown) { TextFieldState(shown) }
    val warning = stringResource(R.string.entry_edit_series_type_resets)
    val isResetting = state.current.changesType(genres = form.genres, sourceName = state.sourceName)

    ExposedDropdownMenuBox(expanded = isExpanded, onExpandedChange = { isExpanded = it }) {
        CompactTextField(
            state = field,
            isReadOnly = true,
            label = stringResource(R.string.entry_edit_series_type),
            trailingIcon = {
                ExposedDropdownMenuDefaults.TrailingIcon(expanded = isExpanded, modifier = Modifier.padding(12.dp))
            },
            supportingText = resetWarning(warning).takeIf { isResetting },
            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(expanded = isExpanded, onDismissRequest = { isExpanded = false }) {
            SeriesType.entries.forEach { option ->
                DropdownMenuItem(
                    text = { Text(stringResource(option.label)) },
                    onClick = {
                        if (option != type) form.genres = form.genres.withSeriesType(option)
                        isExpanded = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

private fun resetWarning(warning: String): @Composable () -> Unit = { Text(warning) }

private val SeriesType.label: Int
    get() =
        when (this) {
            SeriesType.MANGA -> R.string.entry_edit_type_manga
            SeriesType.MANHWA -> R.string.entry_edit_type_manhwa
            SeriesType.MANHUA -> R.string.entry_edit_type_manhua
            SeriesType.COMIC -> R.string.entry_edit_type_comic
            SeriesType.WEBTOON -> R.string.entry_edit_type_webtoon
        }
