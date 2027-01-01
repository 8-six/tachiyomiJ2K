package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalReduceMotion
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiRestoreButton
import eu.kanade.tachiyomi.core.ui.components.TachiSettingInfo
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSettingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.feature.settings.state.SettingsItem
import eu.kanade.tachiyomi.core.ui.R as UiR

private const val HIGHLIGHT_ALPHA = 0.24f
private const val HIGHLIGHT_FLASHES = 2
private const val HIGHLIGHT_FLASH_MILLIS = 500
private val SECTION_ICON_CIRCLE = 36.dp
private val SECTION_ICON_SIZE = 20.dp

// The 36 dp circle keeps its room inside the 64 dp row at 280 dpi, where whole dp padding rounds over it.
private val SectionIconRoom = 13.5.dp

@Composable
internal fun SettingsBackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTooltip(label = stringResource(UiR.string.ui_back), modifier = modifier) {
        TachiIconButton(
            onClick = onBack,
            modifier = Modifier.size(TachiTokens.TouchTarget),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(UiR.string.ui_back),
            )
        }
    }
}

@Composable
internal fun SettingsCategory(
    @StringRes titleRes: Int,
    modifier: Modifier = Modifier,
) {
    TachiGroupTitle(title = stringResource(titleRes), modifier = modifier)
}

/** A section of the main page. J2K puts its icon in a tonal circle, hidden when "Icons in Settings" is off. */
@Composable
internal fun SettingsSectionRow(
    @StringRes titleRes: Int,
    @StringRes summaryRes: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes iconRes: Int? = null,
) {
    TachiSettingRow(
        leadingRoom = SectionIconRoom,
        leadingContent =
            iconRes?.let { icon ->
                {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .size(SECTION_ICON_CIRCLE)
                                .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                    ) {
                        Icon(
                            painter = painterResource(icon),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(SECTION_ICON_SIZE),
                        )
                    }
                }
            },
        supportingContent = { Text(text = stringResource(summaryRes)) },
        modifier =
            modifier
                .fillMaxWidth()
                .clickable(role = Role.Button, onClick = onClick),
    ) {
        Text(text = stringResource(titleRes))
    }
}

/** The title of a row, with J2K's red asterisk when the setting differs from its default. */
@Composable
internal fun SettingsTitle(
    item: SettingsItem,
    isModified: Boolean,
    modifier: Modifier = Modifier,
) {
    TachiSettingTitle(title = stringResource(item.titleRes), isModified = isModified, modifier = modifier)
}

@Composable
internal fun RestoreButton(
    item: SettingsItem,
    defaultLabel: String?,
    marks: SettingsMarks,
    modifier: Modifier = Modifier,
) {
    TachiRestoreButton(defaultLabel = defaultLabel, onRestore = { marks.onRestore(item.key) }, modifier = modifier)
}

@Composable
internal fun SettingsInfoText(
    @StringRes textRes: Int,
    modifier: Modifier = Modifier,
) {
    TachiSettingInfo(text = stringResource(textRes), modifier = modifier)
}

/** Scrolls a row that search opened into view and flashes a layer over it, as J2K does. */
@Composable
internal fun SettingsHighlight(
    isHighlighted: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val requester = remember { BringIntoViewRequester() }
    val flash = remember { Animatable(0f) }
    val isReduceMotion = LocalReduceMotion.current
    val color = MaterialTheme.colorScheme.primary

    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            // An unmeasured row has no bounds yet, so bringing it into view waits for the first frame.
            withFrameNanos { }
            requester.bringIntoView()

            if (!isReduceMotion) {
                repeat(HIGHLIGHT_FLASHES) {
                    flash.animateTo(1f, tween(HIGHLIGHT_FLASH_MILLIS))
                    flash.animateTo(0f, tween(HIGHLIGHT_FLASH_MILLIS))
                }
            }
        }
    }

    Box(
        modifier =
            modifier
                .bringIntoViewRequester(requester)
                .drawWithContent {
                    drawContent()
                    drawRect(color.copy(alpha = HIGHLIGHT_ALPHA * flash.value))
                },
    ) {
        content()
    }
}
