package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.screens.EntryTracking
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent

const val ENTRY_FAVORITE_BUTTON_TAG = "entry_favorite_button"
const val ENTRY_TRACKING_BUTTON_TAG = "entry_tracking_button"

private val ActionMinHeight = 64.dp
private val ActionShape = RoundedCornerShape(20.dp)
private val ActionLabelMinSize = 9.sp
private val ActionLabelMaxSize = 14.sp
private val ActionLabelStep = 1.sp

// "WebView" fits a button at the full size; "Compartilhar" and "Monitoramento" do not.
private const val AUTO_SIZE_MIN_CHARS = 8

/**
 * J2K's header buttons: favorite, tracking, web view and share. The local source has no web page, so its works show
 * no web view or share button. The tracking button shows while the app passes [tracking].
 */
@Suppress("LongParameterList") // The header's own flags, its event sink and the optional tracking button.
@Composable
internal fun EntryHeaderActions(
    isFavorite: Boolean,
    isLocal: Boolean,
    hasCategories: Boolean,
    onWorkEvent: (EntryWorkEvent) -> Unit,
    modifier: Modifier = Modifier,
    tracking: EntryTracking? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        FavoriteAction(
            isFavorite = isFavorite,
            hasCategories = hasCategories,
            onWorkEvent = onWorkEvent,
            modifier = Modifier.weight(1f),
        )

        tracking?.let { button -> TrackingAction(tracking = button, modifier = Modifier.weight(1f)) }

        if (!isLocal) {
            HeaderAction(
                icon = painterResource(R.drawable.ic_open_in_webview_24dp),
                label = stringResource(R.string.entry_browser),
                onClick = { onWorkEvent(EntryWorkEvent.OpenedInBrowser) },
                modifier = Modifier.weight(1f),
            )
            HeaderAction(
                icon = rememberVectorPainter(Icons.Filled.Share),
                label = stringResource(R.string.entry_share),
                onClick = { onWorkEvent(EntryWorkEvent.Shared) },
                modifier = Modifier.weight(1f),
            )
        }
    }
}

// J2K: "Tracking" with the sync icon, or "Tracked" with a check, lit, once a tracker links the work.
@Composable
private fun TrackingAction(
    tracking: EntryTracking,
    modifier: Modifier = Modifier,
) {
    val isTracked = tracking.linkedCount > 0
    val description =
        pluralStringResource(
            id = R.plurals.entry_tracked_count,
            count = tracking.linkedCount,
            tracking.linkedCount,
        )

    HeaderAction(
        icon = if (isTracked) rememberVectorPainter(Icons.Filled.Check) else painterResource(R.drawable.ic_sync_24dp),
        label = stringResource(if (isTracked) R.string.entry_tracked else R.string.entry_tracking),
        onClick = tracking.onClick,
        modifier = modifier.testTag(ENTRY_TRACKING_BUTTON_TAG).semantics { stateDescription = description },
        toggle = HeaderActionToggle(isChecked = isTracked),
    )
}

// J2K: a tap adds the work, or on a work in the library opens a menu to remove it or edit its categories; a long press
// opens the category sheet either way.
@Composable
private fun FavoriteAction(
    isFavorite: Boolean,
    hasCategories: Boolean,
    onWorkEvent: (EntryWorkEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    var isMenuOpen by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        HeaderAction(
            icon = rememberVectorPainter(if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder),
            label = stringResource(if (isFavorite) R.string.entry_in_library else R.string.entry_add_to_library),
            onClick = {
                if (isFavorite) isMenuOpen = true else onWorkEvent(EntryWorkEvent.FavoriteToggled)
            },
            modifier = Modifier.testTag(ENTRY_FAVORITE_BUTTON_TAG),
            toggle =
                HeaderActionToggle(
                    isChecked = isFavorite,
                    onLongClick = { onWorkEvent(EntryWorkEvent.CategoriesEditOpened) },
                ),
        )

        DropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            DropdownMenuItem(
                text = { Text(stringResource(R.string.entry_remove_from_library)) },
                onClick = {
                    isMenuOpen = false
                    onWorkEvent(EntryWorkEvent.FavoriteToggled)
                },
            )

            if (hasCategories) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.entry_edit_categories)) },
                    onClick = {
                        isMenuOpen = false
                        onWorkEvent(EntryWorkEvent.CategoriesEditOpened)
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HeaderAction(
    icon: Painter,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    toggle: HeaderActionToggle = HeaderActionToggle(),
) {
    val colors = MaterialTheme.colorScheme
    val container = if (toggle.isChecked) colors.primaryContainer else colors.surfaceContainerHigh
    val content = if (toggle.isChecked) colors.onPrimaryContainer else colors.onSurface

    Surface(
        color = container,
        contentColor = content,
        shape = ActionShape,
        modifier = modifier,
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = ActionMinHeight)
                    .combinedClickable(role = Role.Button, onLongClick = toggle.onLongClick, onClick = onClick)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(painter = icon, contentDescription = null, modifier = Modifier.size(24.dp))
            val isOneWord = label.none { character -> character.isWhitespace() }
            val isScaledUp = LocalDensity.current.fontScale > 1f
            val isLongWord = isOneWord && label.length > AUTO_SIZE_MIN_CHARS

            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                textAlign = TextAlign.Center,
                maxLines = if (isOneWord) 1 else 2,
                overflow = TextOverflow.Ellipsis,
                // Shrink a long single-word label instead of breaking it; multi-word labels wrap between words.
                // Each size the search tries is a text layout in the entry's first frame, so labels that fit skip it.
                autoSize =
                    if (isScaledUp || isLongWord) {
                        TextAutoSize.StepBased(
                            minFontSize = ActionLabelMinSize,
                            maxFontSize = ActionLabelMaxSize,
                            stepSize = ActionLabelStep,
                        )
                    } else {
                        null
                    },
                modifier = Modifier.padding(top = 4.dp),
            )
        }
    }
}
