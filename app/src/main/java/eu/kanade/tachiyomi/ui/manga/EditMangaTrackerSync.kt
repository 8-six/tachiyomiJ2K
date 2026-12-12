package eu.kanade.tachiyomi.ui.manga

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata

// 8SIX -->

/** The fields compared, in the order of the edit sheet. The cover has its own picker. */
private val COMPARED_FIELDS =
    listOf(
        TrackMangaMetadata.Field.TITLE,
        TrackMangaMetadata.Field.AUTHORS,
        TrackMangaMetadata.Field.ARTISTS,
        TrackMangaMetadata.Field.DESCRIPTION,
        TrackMangaMetadata.Field.STATUS,
        TrackMangaMetadata.Field.TAGS,
    )

internal fun fieldLabelRes(field: TrackMangaMetadata.Field) =
    when (field) {
        TrackMangaMetadata.Field.TITLE -> R.string.title
        TrackMangaMetadata.Field.AUTHORS -> R.string.author
        TrackMangaMetadata.Field.ARTISTS -> R.string.artist
        TrackMangaMetadata.Field.DESCRIPTION -> R.string.description
        TrackMangaMetadata.Field.COVER -> R.string.cover
        TrackMangaMetadata.Field.TAGS -> R.string.tags
        TrackMangaMetadata.Field.STATUS -> R.string.status
    }

private fun previewOf(
    field: TrackMangaMetadata.Field,
    metadata: TrackMangaMetadata,
    statuses: Array<String>,
): String? =
    when (field) {
        TrackMangaMetadata.Field.TITLE -> metadata.title
        TrackMangaMetadata.Field.AUTHORS -> metadata.authors
        TrackMangaMetadata.Field.ARTISTS -> metadata.artists
        TrackMangaMetadata.Field.DESCRIPTION -> metadata.description
        TrackMangaMetadata.Field.TAGS -> metadata.tags?.joinToString(", ")
        TrackMangaMetadata.Field.STATUS -> metadata.status?.let { statuses.getOrNull(it) }
        TrackMangaMetadata.Field.COVER -> metadata.coverUrl
    }?.takeIf { it.isNotBlank() }

/** What the edit sheet shows now for a field: the edited value, or the source's when it wasn't edited. */
private fun currentOf(
    field: TrackMangaMetadata.Field,
    state: EditMangaState,
    statuses: Array<String>,
): String? {
    val manga = state.manga
    return when (field) {
        TrackMangaMetadata.Field.TITLE -> state.title.ifBlank { manga.title }
        TrackMangaMetadata.Field.AUTHORS -> state.author.ifBlank { manga.author.orEmpty() }
        TrackMangaMetadata.Field.ARTISTS -> state.artist.ifBlank { manga.artist.orEmpty() }
        TrackMangaMetadata.Field.DESCRIPTION -> state.description.ifBlank { manga.description.orEmpty() }
        TrackMangaMetadata.Field.STATUS -> statuses.getOrNull(state.status)
        TrackMangaMetadata.Field.TAGS -> state.tags.joinToString(", ")
        TrackMangaMetadata.Field.COVER -> null
    }?.takeIf { it.isNotBlank() }
}

/**
 * Every field next to what each tracker has for it: pick a tracker (or keep the current value) per field, or take
 * everything a tracker has at once, then apply. Nothing in the sheet changes before "Apply".
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun TrackerCompareDialog(
    state: EditMangaState,
    actions: EditMangaActions,
    onDismiss: () -> Unit,
) {
    LaunchedEffect(Unit) { actions.onLoadTrackers() }
    val statuses = stringArrayResource(R.array.manga_statuses)
    // Field to the tracker its value is taken from; absent keeps the current value
    val chosen = remember { mutableStateMapOf<TrackMangaMetadata.Field, Int>() }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.fillMaxWidth(0.94f).fillMaxHeight(0.86f),
        ) {
            Column(modifier = Modifier.padding(vertical = 20.dp)) {
                Text(
                    stringResource(R.string.compare_trackers),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(horizontal = 24.dp),
                )
                Text(
                    stringResource(R.string.compare_trackers_info),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                )
                // Everything one tracker has, in one tap
                FlowRow(
                    modifier = Modifier.padding(horizontal = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    state.trackers.forEach { source ->
                        val data = state.trackerData[source.serviceId] as? TrackerData.Loaded ?: return@forEach
                        AssistChip(
                            onClick = {
                                COMPARED_FIELDS.forEach { field ->
                                    if (previewOf(field, data.metadata, statuses) != null) chosen[field] = source.serviceId
                                }
                            },
                            label = { Text(stringResource(R.string.all_from_tracker, source.name)) },
                        )
                    }
                }
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    COMPARED_FIELDS.forEach { field ->
                        item(key = field.key) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                            ) {
                                Column(modifier = Modifier.padding(vertical = 8.dp)) {
                                    Text(
                                        stringResource(fieldLabelRes(field)),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                                    )
                                    CompareOption(
                                        name = stringResource(R.string.keep_current),
                                        value = currentOf(field, state, statuses),
                                        selected = field !in chosen,
                                        onClick = { chosen.remove(field) },
                                    )
                                    state.trackers.forEach { source ->
                                        when (val data = state.trackerData[source.serviceId]) {
                                            is TrackerData.Loaded -> {
                                                val preview = previewOf(field, data.metadata, statuses)
                                                CompareOption(
                                                    name = source.name,
                                                    value = preview,
                                                    selected = chosen[field] == source.serviceId,
                                                    enabled = preview != null,
                                                    onClick = { chosen[field] = source.serviceId },
                                                )
                                            }
                                            is TrackerData.Failed ->
                                                CompareOption(
                                                    name = source.name,
                                                    value = null,
                                                    error = data.message,
                                                    selected = false,
                                                    enabled = false,
                                                )
                                            else ->
                                                CompareOption(
                                                    name = source.name,
                                                    value = null,
                                                    loading = true,
                                                    selected = false,
                                                    enabled = false,
                                                )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (chosen.isNotEmpty()) TextButton(onClick = { chosen.clear() }) { Text(stringResource(R.string.reset)) }
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
                    Button(
                        enabled = chosen.isNotEmpty(),
                        onClick = {
                            chosen.forEach { (field, serviceId) -> actions.onApplyField(field, serviceId) }
                            onDismiss()
                        },
                        modifier = Modifier.padding(start = 8.dp),
                    ) {
                        Text(
                            if (chosen.isEmpty()) {
                                stringResource(R.string.apply)
                            } else {
                                stringResource(R.string.apply_count, chosen.size)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompareOption(
    name: String,
    value: String?,
    selected: Boolean,
    enabled: Boolean = true,
    loading: Boolean = false,
    error: String? = null,
    onClick: () -> Unit = {},
) {
    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .selectable(selected = selected, enabled = enabled, onClick = onClick)
                .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.Top,
    ) {
        RadioButton(selected = selected, onClick = null, enabled = enabled, modifier = Modifier.padding(12.dp))
        Column(modifier = Modifier.weight(1f).padding(top = 10.dp, bottom = 10.dp, end = 12.dp)) {
            Text(name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            when {
                loading -> CircularProgressIndicator(modifier = Modifier.padding(top = 4.dp).size(16.dp), strokeWidth = 2.dp)
                error != null -> Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                value == null ->
                    Text(
                        stringResource(R.string.tracker_not_provided),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                else -> Text(value, style = MaterialTheme.typography.bodyMedium, maxLines = 4, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}
// 8SIX <--
