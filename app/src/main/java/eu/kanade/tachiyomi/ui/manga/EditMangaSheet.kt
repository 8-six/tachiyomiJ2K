package eu.kanade.tachiyomi.ui.manga

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.InputChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.load
import coil.request.Parameters
import eu.kanade.tachiyomi.R
import eu.kanade.tachiyomi.data.database.models.Manga
import eu.kanade.tachiyomi.data.image.coil.MangaCoverFetcher
import eu.kanade.tachiyomi.data.image.coil.loadManga
import eu.kanade.tachiyomi.data.track.model.TrackMangaMetadata
import eu.kanade.tachiyomi.util.view.Motion

// KMK -->
// Compose Material 3 layout modelled on Komikku's EditMangaDialog
sealed interface CoverChange {
    data object None : CoverChange

    data object Reset : CoverChange

    data class Custom(
        val uri: Uri,
    ) : CoverChange
}

/**
 * Editable state of the edit panel. Seeded by [EditMangaDialog] from the manga's custom values.
 */
class EditMangaState(
    val manga: Manga,
    val isLocal: Boolean,
    val originalGenres: List<String>,
    val oldSeriesType: Int,
    val languages: List<String>,
    val languageName: (String) -> String,
    val seriesTypeFor: (List<String>) -> Int,
) {
    var title by mutableStateOf("")
    var author by mutableStateOf("")
    var artist by mutableStateOf("")
    var description by mutableStateOf("")
    var status by mutableIntStateOf(0)
    var seriesType by mutableIntStateOf(oldSeriesType)
    var lang by mutableStateOf("")
    var cover by mutableStateOf<CoverChange>(CoverChange.None)
    var coverWide by mutableStateOf(false)
    var autofillBusy by mutableStateOf(false)
    var trackers by mutableStateOf<List<TrackerSource>>(emptyList())
    val trackerData = mutableStateMapOf<Int, TrackerData>()

    // 8SIX: whether the manga has a cover of its own that resetting would remove
    var hasCustomCover by mutableStateOf(false)
    var coverBusy by mutableStateOf(false)

    // 8SIX: the sheet's second page, every tracker cover in a grid
    var coverGalleryOpen by mutableStateOf(false)
    var pickedCoverUrl by mutableStateOf<String?>(null)

    // 8SIX: how the cover picker orders each tracker's covers, and the cover languages wanted first
    var coverSort by mutableStateOf(CoverSort.VOLUME)
    var coverLanguageOrder by mutableStateOf<List<String>>(emptyList())
    var pendingTag by mutableStateOf("")
    val tags = mutableStateListOf<String>()

    val resetsReadingMode get() = seriesType != oldSeriesType

    fun setTags(newTags: List<String>) {
        // 8SIX: no repeats, case-insensitively: the tag chips are keyed by name
        val unique = newTags.distinctBy { it.lowercase() }
        tags.clear()
        tags.addAll(unique)
        seriesType = seriesTypeFor(unique)
    }

    fun moveTag(
        from: Int,
        to: Int,
    ) {
        if (from !in tags.indices || to !in tags.indices) return
        tags.add(to, tags.removeAt(from))
    }

    /** Moves the typed comma separated text into the tag list. */
    fun commitPendingTag() {
        val added = pendingTag.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        pendingTag = ""
        if (added.isNotEmpty()) setTags(tags + added)
    }
}

/** A tracker of the manga that can provide its details. */
class TrackerSource(
    val serviceId: Int,
    val name: String,
)

/** What a tracker answered when asked for the manga's details, for previewing before anything is applied. */
sealed interface TrackerData {
    data object Loading : TrackerData

    data class Loaded(
        val metadata: TrackMangaMetadata,
        val covers: List<TrackMangaMetadata.CoverCandidate>,
    ) : TrackerData

    data class Failed(
        val message: String,
    ) : TrackerData
}

class EditMangaActions(
    val onCoverClick: () -> Unit,
    val onLoadTrackers: () -> Unit,
    val onApplyField: (TrackMangaMetadata.Field, Int) -> Unit,
    val onPickCover: (String) -> Unit,
    // 8SIX: the size of a cover the tracker didn't give one for, read from the start of the image
    val measureCover: suspend (String) -> Pair<Int, Int>?,
    val canPasteCover: () -> Boolean,
    val onPasteCover: () -> Unit,
    val onAutofill: () -> Unit,
    val onResetTags: () -> Unit,
    val onSave: () -> Unit,
    val onCancel: () -> Unit,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditMangaSheet(
    state: EditMangaState,
    actions: EditMangaActions,
) {
    val manga = state.manga
    var compareOpen by remember { mutableStateOf(false) }
    val scroll = rememberScrollState()
    // 8SIX: "See all" turns the sheet into a page of every tracker cover; back returns with the details as they were.
    // Material 3 forward/backward motion between the two pages
    AnimatedContent(
        targetState = state.coverGalleryOpen,
        transitionSpec = { editPageTransition(forward = targetState) },
        label = "edit_page",
    ) { gallery ->
        if (gallery) {
            TrackerCoverGallery(state, actions)
            return@AnimatedContent
        }
        Column(modifier = Modifier.imePadding()) {
            EditSheetHeader(actions)
            Column(
                modifier =
                    Modifier
                        .verticalScroll(scroll)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // 8SIX: grouped cards in the cover's colors, like the settings of Material 3 apps.
                // The cover card's header works like the chapter list's (sort, gallery, paste), and the trackers'
                // covers are picked right below the cover, like global search rows.
                EditCard(stringResource(R.string.cover), action = { CoverHeaderActions(state, actions) }) {
                    CoverRow(state, actions) { EditMangaCover(state, actions) }
                }

                EditCard(
                    stringResource(R.string.edit_section_details),
                    // 8SIX: filling the fields from the trackers belongs with the fields
                    action = {
                        if (state.trackers.isNotEmpty()) {
                            HeaderIconButton(
                                Icons.AutoMirrored.Filled.CompareArrows,
                                stringResource(R.string.compare_trackers),
                                { compareOpen = true },
                            )
                            HeaderIconButton(
                                Icons.Default.AutoFixHigh,
                                stringResource(R.string.autofill),
                                actions.onAutofill,
                                enabled = !state.autofillBusy,
                            )
                        }
                    },
                ) {
                    val local = state.isLocal
                    EditTextField(
                        value = state.title,
                        onValueChange = { state.title = it },
                        label = stringResource(R.string.title),
                        original = if (local) manga.url else manga.originalTitle,
                        canRestore = !local,
                        singleLine = true,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EditTextField(
                            state.author,
                            { state.author = it },
                            stringResource(R.string.author),
                            original = manga.originalAuthor.takeIf { !local },
                            canRestore = !local,
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                        EditTextField(
                            state.artist,
                            { state.artist = it },
                            stringResource(R.string.artist),
                            original = manga.originalArtist.takeIf { !local },
                            canRestore = !local,
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    EditTextField(
                        state.description,
                        { state.description = it },
                        stringResource(R.string.description),
                        original = manga.originalDescription.takeIf { !local },
                        canRestore = !local,
                        minLines = 3,
                    )
                    if (local) {
                        val languages = state.languages
                        DropdownField(
                            label = stringResource(R.string.language),
                            options = languages.map(state.languageName),
                            selected = languages.indexOf(state.lang).coerceAtLeast(0),
                            onSelected = { state.lang = languages[it] },
                        )
                    }
                }

                EditCard(stringResource(R.string.edit_section_classification)) {
                    val statuses = stringArrayResource(R.array.manga_statuses)
                    val types = stringArrayResource(R.array.series_type)
                    // Full width: long statuses like "Publishing finished" fit
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DropdownField(
                            label = stringResource(R.string.status),
                            options = statuses.toList(),
                            selected = state.status.coerceIn(0, statuses.lastIndex),
                            onSelected = { state.status = it },
                            supportingText =
                                manga.originalStatus
                                    .takeIf { !state.isLocal && it != state.status }
                                    ?.let { statuses.getOrNull(it) }
                                    ?.let { stringResource(R.string.source_value, it) },
                        )
                        DropdownField(
                            label = stringResource(R.string.series_type),
                            options = types.toList(),
                            selected = (state.seriesType - 1).coerceIn(0, types.lastIndex),
                            onSelected = { state.seriesType = it + 1 },
                            supportingText =
                                if (state.resetsReadingMode) {
                                    stringResource(
                                        R.string.changing_will_reset_reading_mode,
                                    )
                                } else {
                                    null
                                },
                        )
                    }
                }

                EditCard(
                    title = stringResource(R.string.tags) + if (state.tags.isNotEmpty()) " (${state.tags.size})" else "",
                    action = {
                        // 8SIX: only offered when it would change something (it used to show on untouched tags)
                        val noOriginal = manga.originalGenre.isNullOrBlank() || state.isLocal
                        val tagsChanged =
                            if (noOriginal) {
                                state.tags.isNotEmpty()
                            } else {
                                state.tags.size != state.originalGenres.size ||
                                    state.tags.any { tag -> state.originalGenres.none { it.equals(tag, ignoreCase = true) } }
                            }
                        if (tagsChanged) {
                            TextButton(onClick = actions.onResetTags) {
                                Text(stringResource(if (noOriginal) R.string.clear_tags else R.string.reset_tags))
                            }
                        }
                    },
                ) {
                    TagEditor(state)
                }

                Spacer(Modifier.height(16.dp))
            }
        }
    }

    if (compareOpen) TrackerCompareDialog(state, actions, onDismiss = { compareOpen = false })
}

@Composable
private fun EditSheetHeader(actions: EditMangaActions) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 24.dp, end = 16.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.edit_details),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            TextButton(onClick = actions.onCancel) { Text(stringResource(android.R.string.cancel)) }
            Button(onClick = actions.onSave) { Text(stringResource(R.string.save)) }
        }
        HorizontalDivider()
    }
}

// 8SIX -->

/** A group of fields on a card in the cover's colors, with its heading and an optional action at its end. */
@Composable
private fun EditCard(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp, top = 4.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().heightIn(min = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                action?.invoke()
            }
            // The header's end padding is smaller so its icons line up with the card's edge
            Column(modifier = Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) { content() }
        }
    }
}

/**
 * The tags as chips: tap one to move it, its cross removes it. Custom tags are highlighted, and the source's tags
 * that were removed are offered back below. New tags are typed comma separated.
 */
@OptIn(ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)
@Composable
private fun TagEditor(state: EditMangaState) {
    if (state.tags.isEmpty()) {
        Text(
            stringResource(R.string.no_tags),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        state.tags.forEachIndexed { index, tag ->
            key(tag) {
                val isCustom = state.originalGenres.none { it.equals(tag, ignoreCase = true) }
                var menuOpen by remember { mutableStateOf(false) }
                InputChip(
                    selected = isCustom,
                    onClick = { menuOpen = true },
                    label = {
                        Text(tag)
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.move_tag_first)) },
                                enabled = index > 0,
                                onClick = {
                                    menuOpen = false
                                    state.moveTag(index, 0)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.move_tag_earlier)) },
                                enabled = index > 0,
                                onClick = {
                                    menuOpen = false
                                    state.moveTag(index, index - 1)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.move_tag_later)) },
                                enabled = index < state.tags.lastIndex,
                                onClick = {
                                    menuOpen = false
                                    state.moveTag(index, index + 1)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.remove)) },
                                onClick = {
                                    menuOpen = false
                                    state.setTags(state.tags - tag)
                                },
                            )
                        }
                    },
                    trailingIcon = {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = stringResource(R.string.remove),
                            modifier =
                                Modifier
                                    .size(InputChipDefaults.IconSize)
                                    .clip(RoundedCornerShape(50))
                                    .combinedClickable(onClick = { state.setTags(state.tags - tag) }),
                        )
                    },
                )
            }
        }
    }
    OutlinedTextField(
        value = state.pendingTag,
        onValueChange = { state.pendingTag = it },
        label = { Text(stringResource(R.string.add_tag)) },
        supportingText = { Text(stringResource(R.string.add_tag_hint)) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { state.commitPendingTag() }),
        trailingIcon = {
            IconButton(onClick = { state.commitPendingTag() }, enabled = state.pendingTag.isNotBlank()) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.add_tag))
            }
        },
        modifier = Modifier.fillMaxWidth(),
    )
    val removed = state.originalGenres.filter { original -> state.tags.none { it.equals(original, ignoreCase = true) } }
    if (removed.isNotEmpty() && !state.isLocal) {
        Text(stringResource(R.string.removed_source_tags), style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            removed.forEach { tag ->
                AssistChip(
                    onClick = { state.setTags(state.tags + tag) },
                    label = { Text(tag) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null,
                            modifier = Modifier.size(AssistChipDefaults.IconSize),
                        )
                    },
                )
            }
        }
    }
}
// 8SIX <--

/**
 * The cover being edited, the first cell of the cover row and the same size as the trackers' covers: a tap picks one
 * from the gallery, a long press offers paste, and reset sits on it when there's something to reset to.
 */
@Composable
private fun EditMangaCover(
    state: EditMangaState,
    actions: EditMangaActions,
) {
    var menuOpen by remember { mutableStateOf(false) }
    // Read from the loaded image, so the current cover shows its size like the others
    var loadedSize by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val canReset =
        !state.isLocal &&
            (state.cover is CoverChange.Custom || (state.cover is CoverChange.None && state.hasCustomCover))
    CoverCell(
        label = stringResource(R.string.cover_current),
        selected = false,
        onClick = actions.onCoverClick,
        onLongClick = { if (actions.canPasteCover()) menuOpen = true },
        size = loadedSize,
        load = { view ->
            view.contentDescription = view.context.getString(R.string.cover_of_image)
            val onLoaded: (android.graphics.drawable.Drawable) -> Unit = {
                if (it.intrinsicHeight > 0) {
                    state.coverWide = it.intrinsicWidth.toFloat() / it.intrinsicHeight >= WIDE_COVER_RATIO
                    loadedSize = it.intrinsicWidth to it.intrinsicHeight
                }
            }
            when (val change = state.cover) {
                is CoverChange.Custom -> view.load(change.uri) { listener(onSuccess = { _, r -> onLoaded(r.drawable) }) }
                CoverChange.Reset ->
                    view.load(
                        state.manga,
                        builder = {
                            parameters(Parameters.Builder().set(MangaCoverFetcher.useCustomCover, false).build())
                            listener(onSuccess = { _, r -> onLoaded(r.drawable) })
                        },
                    )
                CoverChange.None -> view.loadManga(state.manga) { listener(onSuccess = { _, r -> onLoaded(r.drawable) }) }
            }
        },
    ) {
        if (canReset) {
            FilledTonalIconButton(
                onClick = {
                    state.cover = CoverChange.Reset
                    state.pickedCoverUrl = null
                },
                modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(32.dp),
            ) {
                Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.reset_cover), modifier = Modifier.size(18.dp))
            }
        }
        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(android.R.string.paste)) },
                onClick = {
                    menuOpen = false
                    actions.onPasteCover()
                },
            )
        }
    }
}

/**
 * Material 3 forward and backward motion for the sheet's pages: the incoming page slides a tenth of the width from
 * the side it lives on and fades in after the outgoing one has faded out (emphasized decelerate in, accelerate out).
 * Only fades when animations are reduced.
 */
private fun editPageTransition(forward: Boolean): ContentTransform {
    val enterFade = fadeIn(tween(durationMillis = Motion.MEDIUM2.toInt(), delayMillis = 100, easing = Motion.EmphasizedDecelerateEasing))
    val exitFade = fadeOut(tween(durationMillis = Motion.SHORT2.toInt(), easing = Motion.EmphasizedAccelerateEasing))
    if (!Motion.enabled) return enterFade togetherWith exitFade
    val direction = if (forward) 1 else -1
    return (
        slideInHorizontally(tween(Motion.MEDIUM4.toInt(), easing = Motion.EmphasizedDecelerateEasing)) { direction * it / 10 } +
            enterFade
    ) togetherWith
        (
            slideOutHorizontally(
                tween(Motion.MEDIUM4.toInt(), easing = Motion.EmphasizedDecelerateEasing),
            ) { -direction * it / 10 } + exitFade
        )
}

@Composable
private fun EditTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    original: String? = null,
    canRestore: Boolean = false,
    singleLine: Boolean = false,
    // 8SIX: room for multi-line text such as the description, without growing past the sheet
    minLines: Int = 1,
    modifier: Modifier = Modifier,
) {
    // 8SIX: nothing to restore while the field is empty (no override), and it used to show on every untouched field
    val canReset = canRestore && original != null && value.isNotEmpty() && value != original
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        placeholder = original?.takeIf { it.isNotBlank() }?.let { { Text(it, maxLines = 1) } },
        // 8SIX: an unfocused empty field only shows its label, so the original value is spelled out underneath
        supportingText =
            original?.takeIf { value.isEmpty() && it.isNotBlank() }?.let {
                { Text(stringResource(R.string.original_value_, it), maxLines = 1, overflow = TextOverflow.Ellipsis) }
            },
        singleLine = singleLine,
        minLines = minLines,
        maxLines = if (singleLine) 1 else 10,
        trailingIcon =
            if (canReset) {
                {
                    IconButton(onClick = { onValueChange(original.orEmpty()) }) {
                        Icon(Icons.Default.Restore, contentDescription = stringResource(R.string.restore_original))
                    }
                }
            } else {
                null
            },
        modifier = modifier.fillMaxWidth(),
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DropdownField(
    label: String,
    options: List<String>,
    selected: Int,
    onSelected: (Int) -> Unit,
    supportingText: String? = null,
    modifier: Modifier = Modifier,
) {
    var expanded by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        ExposedDropdownMenuBox(
            expanded = expanded,
            onExpandedChange = { expanded = it },
            modifier = Modifier.weight(1f),
        ) {
            OutlinedTextField(
                value = options.getOrElse(selected) { "" },
                onValueChange = {},
                readOnly = true,
                singleLine = true,
                label = { Text(label) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                supportingText = supportingText?.let { { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) } },
                modifier =
                    Modifier
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                        .fillMaxWidth(),
            )
            ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                options.forEachIndexed { index, option ->
                    DropdownMenuItem(
                        text = { Text(option) },
                        onClick = {
                            onSelected(index)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
// KMK <--

// Covers at least this wide (width/height) switch the sheet to a panorama header
private const val WIDE_COVER_RATIO = 1.2f
