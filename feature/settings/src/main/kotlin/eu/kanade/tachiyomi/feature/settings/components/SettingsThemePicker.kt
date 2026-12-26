// The small pages it draws keep their proportions at every density.
@file:Suppress("ktlint:tachi:fixed-gap")

package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTheme
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.ThemeNightMode
import eu.kanade.tachiyomi.core.designsystem.theme.Themes
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.feature.settings.R
import eu.kanade.tachiyomi.feature.settings.state.SettingsUiState
import eu.kanade.tachiyomi.feature.settings.state.darkThemeFor

private val CardWidth = 96.dp
private const val CARD_ASPECT = 0.8f
private const val MAX_CARD_GROWTH = 1.5f
private val CardCorner = 16.dp
private val PreviewInset = 10.dp
private val PreviewGap = 6.dp
private val BlockCorner = 4.dp
private val LineHeight = 5.dp
private val PillHeight = 10.dp
private val CheckSize = 22.dp
private val CardGap = 8.dp
private const val LINE_FRACTION = 0.8f
private const val SHORT_LINE_FRACTION = 0.5f
private const val COVER_ALPHA = 0.35f
private const val LINE_ALPHA = 0.6f

/** The carousel. Its cards are keyed by [Themes.name], and a mix of two themes by [SETTINGS_CURRENT_THEME_KEY]. */
const val SETTINGS_THEMES_TAG = "settings_themes"
const val SETTINGS_CURRENT_THEME_KEY = "current"

/** The one name of a theme that has a J2K name for each of its halves. */
@get:StringRes
internal val Themes.pairNameRes: Int
    get() =
        when (this) {
            Themes.MONET -> R.string.theme_dynamic
            Themes.DEFAULT -> R.string.default_value
            Themes.SPRING_AND_DUSK -> R.string.theme_spring
            Themes.STRAWBERRIES -> R.string.theme_strawberry
            Themes.TEAL_AND_SAPPHIRE -> R.string.theme_ocean
            Themes.TOKYO_NIGHT -> R.string.theme_tokyo
            Themes.YIN_AND_YANG -> R.string.theme_yin_yang
            Themes.LIME -> R.string.theme_lime
            Themes.LAVENDER, Themes.TAKO, Themes.YOTSUBA -> nameRes
        }

/**
 * One row of themes in the proportions of the library's layout picker, each card half light and half dark. A light
 * and a dark theme that were picked apart, as J2K allows, show as one more card until a theme is picked here.
 */
@Composable
internal fun SettingsThemePicker(
    state: SettingsUiState,
    onSelect: (Themes) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current
    val picked = state.pickedTheme
    val pickedIndex = picked?.let(state.themeChoices::indexOf) ?: 0
    // J2K scrolls so the selected theme shows with one neighbour before it.
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (pickedIndex - 1).coerceAtLeast(0))
    // The cards grow with the font, so the names keep fitting under them.
    val cardWidth =
        CardWidth * LocalDensity.current.fontScale.coerceIn(minimumValue = 1f, maximumValue = MAX_CARD_GROWTH)

    LazyRow(
        state = listState,
        contentPadding = PaddingValues(horizontal = TachiTokens.ListHorizontalMargin),
        horizontalArrangement = Arrangement.spacedBy(scaled(CardGap)),
        modifier =
            modifier
                .fillMaxWidth()
                .tachiCard()
                .selectableGroup()
                .padding(vertical = spacing.small)
                .testTag(SETTINGS_THEMES_TAG),
    ) {
        if (picked == null) {
            item(key = SETTINGS_CURRENT_THEME_KEY) {
                ThemeCard(
                    light = state.lightTheme,
                    dark = state.darkTheme,
                    name = stringResource(R.string.theme_current),
                    isAmoled = state.isAmoled,
                    isSelected = true,
                    onClick = {},
                    modifier = Modifier.width(cardWidth).animateItem(),
                )
            }
        }

        items(items = state.themeChoices, key = { theme -> theme.name }) { theme ->
            ThemeCard(
                light = theme,
                dark = state.darkThemeFor(theme),
                name = stringResource(theme.pairNameRes),
                isAmoled = state.isAmoled,
                isSelected = theme == picked,
                onClick = { onSelect(theme) },
                modifier = Modifier.width(cardWidth).animateItem(),
            )
        }
    }
}

@Suppress("LongParameterList") // The two halves, the name, the pure black look and the selection of one card.
@Composable
private fun ThemeCard(
    light: Themes,
    dark: Themes,
    name: String,
    isAmoled: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme
    val borderWidth by animateDpAsState(
        targetValue = if (isSelected) 3.dp else 1.dp,
        animationSpec = motion.fastSpatialSpec(),
        label = "theme frame width",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) colors.primary else colors.outlineVariant,
        animationSpec = motion.fastEffectsSpec(),
        label = "theme frame color",
    )
    val shape = RoundedCornerShape(CardCorner)

    Column(
        modifier =
            modifier
                .clip(shape)
                .selectable(selected = isSelected, role = Role.RadioButton, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(PreviewGap),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(CARD_ASPECT)
                    .clip(shape)
                    .border(borderWidth, borderColor, shape),
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                TachiTheme(theme = light, nightMode = ThemeNightMode.LIGHT) {
                    ThemeHalf(modifier = Modifier.weight(1f))
                }

                TachiTheme(theme = dark, nightMode = ThemeNightMode.DARK, amoled = isAmoled) {
                    ThemeHalf(modifier = Modifier.weight(1f))
                }
            }

            SelectedCheck(isSelected = isSelected, modifier = Modifier.align(Alignment.TopEnd).padding(PreviewGap))
        }

        Text(
            text = name,
            style = MaterialTheme.typography.labelMedium,
            color = if (isSelected) colors.primary else colors.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = PreviewGap),
        )
    }
}

@Composable
private fun SelectedCheck(
    isSelected: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val motion = MaterialTheme.motionScheme

    AnimatedVisibility(
        visible = isSelected,
        modifier = modifier,
        enter = scaleIn(motion.fastSpatialSpec()) + fadeIn(motion.fastEffectsSpec()),
        exit = scaleOut(motion.fastSpatialSpec()) + fadeOut(motion.fastEffectsSpec()),
    ) {
        Box(
            modifier = Modifier.size(CheckSize).background(colors.primary, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = null,
                tint = colors.onPrimary,
                modifier = Modifier.size(CheckSize - 6.dp),
            )
        }
    }
}

// The title, a cover, its line and a button. Both halves draw the same, so only the colors tell them apart. Cover and
// lines are tints of the text colors, as in the layout picker, so they also show on pure black.
@Composable
private fun ThemeHalf(modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme

    Column(
        verticalArrangement = Arrangement.spacedBy(PreviewGap),
        modifier = modifier.fillMaxHeight().background(colors.background).padding(PreviewInset),
    ) {
        PreviewLine(color = colors.onBackground.copy(alpha = LINE_ALPHA), widthFraction = LINE_FRACTION)
        Box(
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(
                        colors.onSurfaceVariant.copy(alpha = COVER_ALPHA),
                        RoundedCornerShape(BlockCorner),
                    ),
        )
        PreviewLine(color = colors.onBackground.copy(alpha = LINE_ALPHA), widthFraction = SHORT_LINE_FRACTION)
        Box(modifier = Modifier.fillMaxWidth().height(PillHeight).background(colors.primary, CircleShape))
    }
}

@Composable
private fun PreviewLine(
    color: Color,
    widthFraction: Float,
) {
    Box(modifier = Modifier.fillMaxWidth(widthFraction).height(LineHeight).background(color, CircleShape))
}
