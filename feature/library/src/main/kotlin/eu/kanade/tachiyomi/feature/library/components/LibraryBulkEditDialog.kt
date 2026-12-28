package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.domain.library.SeriesType
import eu.kanade.tachiyomi.feature.library.R
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkEditForm
import eu.kanade.tachiyomi.feature.library.state.LibraryBulkTag
import eu.kanade.tachiyomi.feature.library.state.LibraryCovers
import eu.kanade.tachiyomi.feature.library.state.LibraryEvent
import eu.kanade.tachiyomi.feature.library.state.toEdit
import eu.kanade.tachiyomi.feature.library.state.withTagsAdded
import eu.kanade.tachiyomi.feature.library.state.withTagsReset
import eu.kanade.tachiyomi.feature.library.state.withoutTag
import eu.kanade.tachiyomi.core.ui.R as UiR

private val FieldSpacing = 8.dp
private val SectionSpacing = 12.dp

/**
 * J2K's "Edit N series" for the picked works: their covers, a status and a series type that open at the value
 * every work shares, and the tags they share, which can be added, removed or reset to the source's.
 */
@Composable
internal fun LibraryBulkEditDialog(
    form: LibraryBulkEditForm,
    covers: LibraryCovers,
    onEvent: (LibraryEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    // A tag still being typed counts on Save, as J2K adds it when the field loses focus.
    var typedTag by rememberSaveable { mutableStateOf("") }
    val change = { next: LibraryBulkEditForm -> onEvent(LibraryEvent.BulkEditChanged(next)) }

    TachiAlertDialog(
        onDismissRequest = { onEvent(LibraryEvent.BulkEditDismissed) },
        modifier = modifier,
        title = {
            val count = form.count

            Text(pluralStringResource(R.plurals.library_edit_series, count, count))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(scaled(FieldSpacing)),
            ) {
                LibraryCoverStack(covers = covers)
                LibraryBulkStatusField(pick = form.status, onPick = { pick -> change(form.copy(status = pick)) })
                LibraryBulkSeriesTypeField(
                    pick = form.seriesType,
                    onPick = { pick -> change(form.copy(seriesType = pick)) },
                )

                if (form.isReadingModeReset) {
                    Text(
                        text = stringResource(R.string.library_edit_resets_reading_mode),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                SharedTags(
                    form = form,
                    typedTag = typedTag,
                    onTypedTagChange = { text -> typedTag = text },
                    onChange = change,
                )
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = { onEvent(LibraryEvent.SelectionEdited(form.withTagsAdded(typedTag).toEdit())) },
            ) {
                Text(stringResource(UiR.string.ui_save))
            }
        },
        dismissButton = {
            TachiTextButton(onClick = { onEvent(LibraryEvent.BulkEditDismissed) }) {
                Text(stringResource(UiR.string.ui_cancel))
            }
        },
    )
}

@Composable
private fun SharedTags(
    form: LibraryBulkEditForm,
    typedTag: String,
    onTypedTagChange: (String) -> Unit,
    onChange: (LibraryBulkEditForm) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(scaled(FieldSpacing))) {
        TachiHeadingText(
            text = stringResource(R.string.library_edit_shared_tags),
            modifier = Modifier.padding(top = scaled(SectionSpacing)),
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(scaled(FieldSpacing))) {
            form.tags.forEach { tag ->
                LibraryBulkTagChip(tag = tag, onRemove = { onChange(form.withoutTag(tag.name)) })
            }

            LibraryAddTagChip(
                text = typedTag,
                onTextChange = onTypedTagChange,
                onDone = {
                    onChange(form.withTagsAdded(typedTag))
                    onTypedTagChange("")
                },
            )
        }

        TachiTonalButton(onClick = { onChange(form.withTagsReset()) }) {
            Text(stringResource(R.string.library_edit_reset_tags))
        }
    }
}

@Preview(widthDp = 360)
@Composable
private fun LibraryBulkEditDialogPreview() {
    TachiTheme(dynamicColor = false) {
        LibraryBulkEditDialog(
            form =
                LibraryBulkEditForm(
                    count = 3,
                    initialSeriesType = SeriesType.MANGA,
                    sharedTags = listOf(LibraryBulkTag("Action"), LibraryBulkTag("Favorites", isCustom = true)),
                ),
            covers = LibraryCovers(),
            onEvent = {},
        )
    }
}
