package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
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
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.TachiDropdownMenu
import eu.kanade.tachiyomi.core.ui.components.TachiMenuAction
import eu.kanade.tachiyomi.core.ui.components.TachiMenuDivider
import eu.kanade.tachiyomi.feature.manga.R
import eu.kanade.tachiyomi.feature.manga.screens.EntryTracking
import eu.kanade.tachiyomi.feature.manga.state.EntryWorkEvent
import eu.kanade.tachiyomi.core.ui.R as UiR

const val ENTRY_FAVORITE_BUTTON_TAG = "entry_favorite_button"
const val ENTRY_TRACKING_BUTTON_TAG = "entry_tracking_button"

private val ActionMinHeight = 48.dp
private val LabelMinSize = 10.sp
private const val BOUNCE_FROM = 0.6f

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
        modifier = modifier.fillMaxWidth().padding(horizontal = LocalTachiSpacing.current.scaled(8.dp)),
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
                label = stringResource(UiR.string.ui_share),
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

        TachiDropdownMenu(expanded = isMenuOpen, onDismissRequest = { isMenuOpen = false }) {
            if (hasCategories) {
                TachiMenuAction(
                    label = stringResource(R.string.entry_edit_categories),
                    icon = painterResource(R.drawable.ic_label_24dp),
                    onClick = {
                        isMenuOpen = false
                        onWorkEvent(EntryWorkEvent.CategoriesEditOpened)
                    },
                )
                TachiMenuDivider()
            }

            TachiMenuAction(
                label = stringResource(R.string.entry_remove_from_library),
                icon = painterResource(R.drawable.ic_heart_off_24dp),
                isDestructive = true,
                onClick = {
                    isMenuOpen = false
                    onWorkEvent(EntryWorkEvent.FavoriteToggled)
                },
            )
        }
    }
}

// J2K's flat button: the icon over its label, no container; the primary color and a small bounce mark it on.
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
    val tint by animateColorAsState(
        targetValue = if (toggle.isChecked) colors.primary else colors.onSurfaceVariant,
        animationSpec = MaterialTheme.motionScheme.defaultEffectsSpec(),
        label = "action",
    )
    val labelStyle = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp)
    val scale = remember { Animatable(1f) }
    val bounce = MaterialTheme.motionScheme.fastSpatialSpec<Float>()
    var isShownChecked by remember { mutableStateOf(toggle.isChecked) }

    // Only a change bounces the icon, never the first frame.
    LaunchedEffect(toggle.isChecked) {
        if (isShownChecked != toggle.isChecked) {
            isShownChecked = toggle.isChecked
            scale.snapTo(BOUNCE_FROM)
            scale.animateTo(targetValue = 1f, animationSpec = bounce)
        }
    }

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .combinedClickable(role = Role.Button, onLongClick = toggle.onLongClick, onClick = onClick)
                .heightIn(min = ActionMinHeight)
                .padding(horizontal = 2.dp, vertical = scaled(6.dp)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.scaled(4.dp)),
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            tint = tint,
            modifier =
                Modifier
                    .size(22.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    },
        )
        Text(
            text = label,
            style = labelStyle,
            color = tint,
            textAlign = TextAlign.Center,
            // One word never breaks in two, and neither does a state such as "In library": it shrinks a little when a
            // large font leaves it no room. A longer offer to act may take two lines.
            autoSize = TextAutoSize.StepBased(minFontSize = LabelMinSize, maxFontSize = labelStyle.fontSize),
            maxLines = if (' ' in label && !toggle.isChecked) 2 else 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
