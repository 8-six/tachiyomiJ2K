package eu.kanade.tachiyomi.feature.settings.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.ui.components.tachiCard

private val CARD_WIDTH = 88.dp
private val PREVIEW_HEIGHT = 136.dp
private val PREVIEW_SHAPE = RoundedCornerShape(12.dp)
private val SELECTED_BORDER = 3.dp
private val UNSELECTED_BORDER = 1.dp
private val CHECK_SIZE = 20.dp
private val BAR_HEIGHT = 18.dp
private val LINE_HEIGHT = 6.dp
private val COVER_WIDTH = 24.dp
private val COVER_HEIGHT = 34.dp
private val NAV_DOT = 8.dp
private const val DIMMED_ALPHA = 0.5f

/** Test tags of the light and dark rows, whose cards are keyed by [Themes.name]. */
const val SETTINGS_LIGHT_THEMES_TAG = "settings_light_themes"
const val SETTINGS_DARK_THEMES_TAG = "settings_dark_themes"

/** A horizontal row of small app previews, one per theme, like J2K's theme picker. */
@Composable
internal fun SettingsThemePicker(
    row: SettingsThemeRow,
    onSelect: (Themes) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val selectedIndex = row.selected?.let(row.themes::indexOf) ?: 0
    // J2K scrolls so the selected theme shows with one neighbour before it.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (selectedIndex - 1).coerceAtLeast(0))

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = spacing.medium),
        horizontalArrangement = Arrangement.spacedBy(spacing.small),
        modifier =
            modifier
                .fillMaxWidth()
                .tachiCard()
                .padding(vertical = spacing.small)
                .testTag(if (row.isDark) SETTINGS_DARK_THEMES_TAG else SETTINGS_LIGHT_THEMES_TAG),
    ) {
        items(items = row.themes, key = { theme -> theme.name }) { theme ->
            ThemeCard(
                theme = theme,
                row = row,
                onClick = { onSelect(theme) },
            )
        }
    }
}

@Composable
private fun ThemeCard(
    theme: Themes,
    row: SettingsThemeRow,
    onClick: () -> Unit,
) {
    val isSelected = theme == row.selected

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .width(CARD_WIDTH)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick)
                .padding(vertical = LocalTachiSpacing.current.extraSmall),
    ) {
        ThemeCardPreview(theme = theme, row = row, isSelected = isSelected)

        Text(
            // A zero-width space after each hyphen gives the device's line breaker a place to wrap
            // "Aurora-da-noite" between its parts; without it the phone split the name inside a part.
            text =
                stringResource(if (row.isDark) theme.darkNameRes else theme.nameRes)
                    .replace(oldValue = "-", newValue = "-\u200B"),
            style = MaterialTheme.typography.bodySmall.copy(hyphens = Hyphens.None),
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = LocalTachiSpacing.current.extraSmall),
        )
    }
}

// The app drawn in [theme], with J2K's border and check on the selected one, faded while the other mode shows.
@Composable
private fun ThemeCardPreview(
    theme: Themes,
    row: SettingsThemeRow,
    isSelected: Boolean,
) {
    val markColor = MaterialTheme.colorScheme.primary
    val markAlpha = if (row.isDimmed) DIMMED_ALPHA else 1f

    Box {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(PREVIEW_HEIGHT)
                    .clip(PREVIEW_SHAPE)
                    .then(
                        if (isSelected) {
                            Modifier.border(SELECTED_BORDER, markColor.copy(alpha = markAlpha), PREVIEW_SHAPE)
                        } else {
                            // An outline keeps the card apart from the page, as with pure black on pure black.
                            Modifier.border(UNSELECTED_BORDER, MaterialTheme.colorScheme.outlineVariant, PREVIEW_SHAPE)
                        },
                    ),
        ) {
            TachiTheme(
                darkTheme = row.isDark,
                theme = theme,
                nightMode = if (row.isDark) ThemeNightMode.DARK else ThemeNightMode.LIGHT,
                amoled = row.isAmoled,
            ) {
                ThemePreview()
            }
        }

        if (isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(LocalTachiSpacing.current.extraSmall)
                        .size(CHECK_SIZE)
                        .alpha(markAlpha)
                        .background(markColor, CircleShape)
                        .padding(2.dp),
            )
        }
    }
}

// A toolbar, an entry with its cover and button, and the bottom bar, drawn in the theme the card shows.
@Composable
private fun ThemePreview() {
    val colors = MaterialTheme.colorScheme

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Box(
            contentAlignment = Alignment.CenterStart,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(BAR_HEIGHT)
                    .background(colors.surface)
                    .padding(horizontal = 6.dp),
        ) {
            PreviewLine(color = colors.onSurface, widthFraction = 0.5f)
        }

        Row(modifier = Modifier.padding(6.dp)) {
            Box(
                modifier =
                    Modifier
                        .size(width = COVER_WIDTH, height = COVER_HEIGHT)
                        .background(colors.surfaceVariant, RoundedCornerShape(4.dp)),
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(start = 6.dp).fillMaxWidth(),
            ) {
                PreviewLine(color = colors.onBackground, widthFraction = 1f)
                PreviewLine(color = colors.onSurfaceVariant, widthFraction = 0.7f)
                PreviewLine(color = colors.onSurfaceVariant, widthFraction = 0.5f)
            }
        }

        Box(
            modifier =
                Modifier
                    .padding(horizontal = 6.dp)
                    .fillMaxWidth(fraction = 0.6f)
                    .height(LINE_HEIGHT * 2)
                    .background(colors.primary, CircleShape),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(6.dp),
        ) {
            PreviewLine(color = colors.onSurfaceVariant, widthFraction = 0.9f)
            PreviewLine(color = colors.onSurfaceVariant, widthFraction = 0.6f)
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().height(BAR_HEIGHT).background(colors.surfaceContainer),
        ) {
            NavDot(color = colors.onSurfaceVariant)
            NavDot(color = colors.primary)
            NavDot(color = colors.onSurfaceVariant)
        }
    }
}

@Composable
private fun PreviewLine(
    color: Color,
    widthFraction: Float,
) {
    Box(
        modifier =
            Modifier
                .fillMaxWidth(widthFraction)
                .height(LINE_HEIGHT)
                .background(color, CircleShape),
    )
}

@Composable
private fun NavDot(color: Color) {
    Box(modifier = Modifier.size(NAV_DOT).fillMaxHeight().background(color, CircleShape))
}
