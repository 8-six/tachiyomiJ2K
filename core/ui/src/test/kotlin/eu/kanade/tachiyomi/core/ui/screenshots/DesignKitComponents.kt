// The kit always draws at the default density.
@file:Suppress("ktlint:tachi:fixed-gap")
@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package eu.kanade.tachiyomi.core.ui.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SliderState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R
import eu.kanade.tachiyomi.core.ui.components.ChapterDownloadButton
import eu.kanade.tachiyomi.core.ui.components.ConnectedAction
import eu.kanade.tachiyomi.core.ui.components.ConnectedActions
import eu.kanade.tachiyomi.core.ui.components.DelayedLoadingState
import eu.kanade.tachiyomi.core.ui.components.EmptyState
import eu.kanade.tachiyomi.core.ui.components.ErrorState
import eu.kanade.tachiyomi.core.ui.components.IncognitoMark
import eu.kanade.tachiyomi.core.ui.components.IncognitoScope
import eu.kanade.tachiyomi.core.ui.components.LoadingState
import eu.kanade.tachiyomi.core.ui.components.NavigationBarStripEffect
import eu.kanade.tachiyomi.core.ui.components.NovelLowContrastText
import eu.kanade.tachiyomi.core.ui.components.SearchLeadingIcon
import eu.kanade.tachiyomi.core.ui.components.ShareTextEffect
import eu.kanade.tachiyomi.core.ui.components.TachiActivityStrip
import eu.kanade.tachiyomi.core.ui.components.TachiAssistChip
import eu.kanade.tachiyomi.core.ui.components.TachiBarField
import eu.kanade.tachiyomi.core.ui.components.TachiBarSearchInput
import eu.kanade.tachiyomi.core.ui.components.TachiButton
import eu.kanade.tachiyomi.core.ui.components.TachiButtonPair
import eu.kanade.tachiyomi.core.ui.components.TachiCard
import eu.kanade.tachiyomi.core.ui.components.TachiCardDepth
import eu.kanade.tachiyomi.core.ui.components.TachiCardGroups
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceButtons
import eu.kanade.tachiyomi.core.ui.components.TachiChoiceRow
import eu.kanade.tachiyomi.core.ui.components.TachiCollapsingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiColorSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiCoverBadge
import eu.kanade.tachiyomi.core.ui.components.TachiCoverBadgeDefaults
import eu.kanade.tachiyomi.core.ui.components.TachiCoverBadgeText
import eu.kanade.tachiyomi.core.ui.components.TachiCoverLabel
import eu.kanade.tachiyomi.core.ui.components.TachiDestructiveButton
import eu.kanade.tachiyomi.core.ui.components.TachiDivider
import eu.kanade.tachiyomi.core.ui.components.TachiDrawer
import eu.kanade.tachiyomi.core.ui.components.TachiDrawerArrow
import eu.kanade.tachiyomi.core.ui.components.TachiDrawerStage
import eu.kanade.tachiyomi.core.ui.components.TachiExtendedFab
import eu.kanade.tachiyomi.core.ui.components.TachiFilledButton
import eu.kanade.tachiyomi.core.ui.components.TachiFilterChip
import eu.kanade.tachiyomi.core.ui.components.TachiFloatingSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiFoldArrow
import eu.kanade.tachiyomi.core.ui.components.TachiFoldCountRow
import eu.kanade.tachiyomi.core.ui.components.TachiFoldRow
import eu.kanade.tachiyomi.core.ui.components.TachiFoldRows
import eu.kanade.tachiyomi.core.ui.components.TachiFoldTitle
import eu.kanade.tachiyomi.core.ui.components.TachiGlobalSearchRow
import eu.kanade.tachiyomi.core.ui.components.TachiGroupBreak
import eu.kanade.tachiyomi.core.ui.components.TachiGroupTitle
import eu.kanade.tachiyomi.core.ui.components.TachiHeadingText
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiIconToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiInputChip
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiLinearProgress
import eu.kanade.tachiyomi.core.ui.components.TachiListItem
import eu.kanade.tachiyomi.core.ui.components.TachiLoadingIndicator
import eu.kanade.tachiyomi.core.ui.components.TachiOptionalRows
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedButton
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedCard
import eu.kanade.tachiyomi.core.ui.components.TachiOutlinedToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiPairButton
import eu.kanade.tachiyomi.core.ui.components.TachiPasswordField
import eu.kanade.tachiyomi.core.ui.components.TachiProgressRing
import eu.kanade.tachiyomi.core.ui.components.TachiRadioButton
import eu.kanade.tachiyomi.core.ui.components.TachiRadioRow
import eu.kanade.tachiyomi.core.ui.components.TachiRestoreButton
import eu.kanade.tachiyomi.core.ui.components.TachiScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSearchBar
import eu.kanade.tachiyomi.core.ui.components.TachiSearchCard
import eu.kanade.tachiyomi.core.ui.components.TachiSearchPageScaffold
import eu.kanade.tachiyomi.core.ui.components.TachiSectionTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSegmentedButtons
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionActions
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionBar
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionCount
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionMark
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionPicks
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionRow
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionSwap
import eu.kanade.tachiyomi.core.ui.components.TachiSelectionTopBar
import eu.kanade.tachiyomi.core.ui.components.TachiSettingInfo
import eu.kanade.tachiyomi.core.ui.components.TachiSettingRow
import eu.kanade.tachiyomi.core.ui.components.TachiSettingTitle
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsGroup
import eu.kanade.tachiyomi.core.ui.components.TachiSettingsItem
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiSheetPages
import eu.kanade.tachiyomi.core.ui.components.TachiSlider
import eu.kanade.tachiyomi.core.ui.components.TachiSnackbarHost
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.core.ui.components.TachiStackedCovers
import eu.kanade.tachiyomi.core.ui.components.TachiStepperRow
import eu.kanade.tachiyomi.core.ui.components.TachiSuggestionChip
import eu.kanade.tachiyomi.core.ui.components.TachiSwap
import eu.kanade.tachiyomi.core.ui.components.TachiSwatch
import eu.kanade.tachiyomi.core.ui.components.TachiSwipeRow
import eu.kanade.tachiyomi.core.ui.components.TachiSwitch
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchOption
import eu.kanade.tachiyomi.core.ui.components.TachiSwitchRow
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.core.ui.components.TachiTabHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTabRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.core.ui.components.TachiTextField
import eu.kanade.tachiyomi.core.ui.components.TachiTipCard
import eu.kanade.tachiyomi.core.ui.components.TachiToggleButton
import eu.kanade.tachiyomi.core.ui.components.TachiTonalButton
import eu.kanade.tachiyomi.core.ui.components.TachiTonalIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTooltip
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.components.TachiTriStateCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiValueRow
import eu.kanade.tachiyomi.core.ui.components.TachiVerticalDivider
import eu.kanade.tachiyomi.core.ui.components.TachiVerticalSlider
import eu.kanade.tachiyomi.core.ui.components.TachiWorkRow
import eu.kanade.tachiyomi.core.ui.components.rememberTachiDrawerState
import eu.kanade.tachiyomi.core.ui.components.tachiCard
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.components.tachiItemColors
import eu.kanade.tachiyomi.core.ui.cover.CoverCaption
import eu.kanade.tachiyomi.core.ui.cover.CoverImage
import eu.kanade.tachiyomi.core.ui.cover.CoverSelectedMark
import eu.kanade.tachiyomi.core.ui.cover.CoverTitle
import eu.kanade.tachiyomi.core.ui.cover.coverSelectionFrame
import eu.kanade.tachiyomi.domain.download.ChapterDownload
import eu.kanade.tachiyomi.domain.download.ChapterDownloadStatus

private val ScreenHeight = 260.dp
private val FabRoom = 180.dp
private val VerticalSliderHeight = 120.dp
private val CoverWidth = 96.dp
private val CoverHeight = 136.dp
private val PickedFrame = 6.dp
private val CardPadding = 12.dp
private val RowGap = 12.dp
private const val PROGRESS = 0.6f

@Suppress("LongMethod") // One specimen after the other.
@Composable
internal fun ButtonSection() {
    KitSection("Buttons") {
        SpecimenRow("TachiButton, TachiFilledButton, TachiTonalButton") {
            TachiButton(text = "Save", onClick = {})
            TachiButton(text = "Disabled", onClick = {}, enabled = false)
            TachiButton(text = "Add", onClick = {}, icon = Icons.Default.Add)
            TachiFilledButton(onClick = {}) { Text("Filled") }
            TachiTonalButton(onClick = {}) { Text("Tonal") }
        }

        SpecimenRow("TachiOutlinedButton, TachiTextButton, TachiDestructiveButton") {
            TachiOutlinedButton(onClick = {}) { Text("Outlined") }
            TachiTextButton(onClick = {}) { Text("Text") }
            TachiDestructiveButton(onClick = {}) { Text("Delete") }
        }

        SpecimenRow("TachiIconButton, TachiTonalIconButton, TachiIconToggleButton") {
            TachiIconButton(icon = Icons.Default.Refresh, contentDescription = null, onClick = {})
            TachiIconButton(icon = Icons.Default.Refresh, contentDescription = null, onClick = {}, enabled = false)
            TachiTonalIconButton(onClick = {}) { KitIcon() }
            TachiIconToggleButton(checked = false, onCheckedChange = {}) { KitIcon() }
            TachiIconToggleButton(checked = true, onCheckedChange = {}) { KitIcon() }
        }

        SpecimenRow("TachiTooltip, on a long press") { TachiTooltip(label = "Refresh") { KitIcon() } }

        SpecimenRow("TachiToggleButton, TachiOutlinedToggleButton") {
            listOf(true, false).forEach { isOn ->
                TachiToggleButton(checked = isOn, onCheckedChange = {}, shapes = toggleShapes()) {
                    Text(if (isOn) "On" else "Off")
                }
            }

            listOf(true, false).forEach { isOn ->
                TachiOutlinedToggleButton(
                    checked = isOn,
                    onCheckedChange = {},
                    shapes = toggleShapes(),
                    colors = ToggleButtonDefaults.colors(containerColor = Color.Transparent),
                    contentPadding = ButtonDefaults.ContentPadding,
                ) {
                    Text(if (isOn) "On" else "Off")
                }
            }
        }

        SpecimenRow("TachiExtendedFab") {
            Box(modifier = Modifier.width(FabRoom)) { Fab(isExpanded = true) }
            Fab(isExpanded = false)
            Box(modifier = Modifier.width(FabRoom)) { Fab(isExpanded = true, isSecondary = true) }
        }

        Specimen("TachiButtonPair") { ButtonPair() }
        Specimen("ConnectedActions") { ConnectedActions(actions = kitActions()) }

        Specimen("TachiSegmentedButtons") {
            TachiSegmentedButtons(options = listOf("Grid", "List", "Compact"), selectedIndex = 0, onSelect = {})
        }

        SpecimenRow("TachiSwap") { TachiSwap(target = "Downloaded") { label -> Text(text = label) } }

        SpecimenRow("ChapterDownloadButton: every status") {
            ChapterDownloadStatus.entries.forEach { status ->
                ChapterDownloadButton(
                    download = ChapterDownload(status = status, progress = PROGRESS),
                    onAction = {},
                )
            }
        }
    }
}

@Composable
private fun ButtonPair() {
    TachiButtonPair(
        other = TachiPairButton(label = "Copy", icon = rememberVectorPainter(Icons.Default.Add), onClick = {}),
        main = TachiPairButton(label = "Move", icon = rememberVectorPainter(Icons.Default.Check), onClick = {}),
    )
}

@Composable
internal fun ChipSection() {
    KitSection("Chips") {
        SpecimenRow("TachiFilterChip") {
            TachiFilterChip(label = "Selected", selected = true, onClick = {})
            TachiFilterChip(label = "Off", selected = false, onClick = {})
            TachiFilterChip(label = "Quiet", selected = false, onClick = {}, isQuiet = true)
        }

        SpecimenRow("TachiInputChip") {
            TachiInputChip(label = "Selected", selected = true, onClick = {})
            TachiInputChip(label = "Off", selected = false, onClick = {})
        }

        SpecimenRow("TachiAssistChip, TachiSuggestionChip") {
            TachiAssistChip(onClick = {}, label = { Text("Assist") })
            TachiSuggestionChip(onClick = {}, label = { Text("Suggestion") })
        }
    }
}

@Composable
internal fun ControlSection() {
    KitSection("Controls") {
        SpecimenRow("TachiCheckbox, TachiTriStateCheckbox, TachiRadioButton, TachiSwitch") {
            TachiCheckbox(checked = true)
            TachiCheckbox(checked = false)
            TachiTriStateCheckbox(state = ToggleableState.Indeterminate)
            TachiRadioButton(selected = true)
            TachiRadioButton(selected = false)
            TachiSwitch(checked = true)
            TachiSwitch(checked = false)
        }

        SpecimenRow("TachiSelectionMark") {
            ToggleableState.entries.forEach { state -> TachiSelectionMark(state = state) }
        }

        Specimen("TachiSlider, TachiVerticalSlider") {
            TachiSlider(state = remember { SliderState(value = PROGRESS) }, onValueChange = {})
            TachiVerticalSlider(
                state = remember { SliderState(value = PROGRESS) },
                onValueChange = {},
                modifier = Modifier.height(VerticalSliderHeight),
            )
        }

        SpecimenRow("TachiColorSwatch, TachiSwatch") {
            TachiColorSwatch(color = Color(0xFFF4ECD8), label = "Sepia", isSelected = true, onClick = {})
            TachiColorSwatch(color = Color(0xFF1B2A36), label = "Navy", isSelected = false, onClick = {})
            TachiSwatch(color = Color(0xFFE8F1E4), label = "Aa", isSelected = false, onClick = {}) {
                Text(text = "Aa", color = Color.Black)
            }
        }
    }
}

@Composable
internal fun ProgressSection() {
    KitSection("Progress") {
        SpecimenRow("TachiLoadingIndicator, TachiProgressRing") {
            TachiLoadingIndicator()
            TachiProgressRing(progress = { PROGRESS })
        }

        Specimen("TachiLinearProgress") { TachiLinearProgress(progress = { PROGRESS }) }
    }
}

@Composable
internal fun CoverSection() {
    val cover = remember { showcaseBitmap() }

    KitSection("Covers") {
        SpecimenRow("CoverImage: grid, TachiTokens.LargeCover, TachiTokens.SmallCover") {
            CoverImage(
                model = cover,
                contentDescription = null,
                modifier = Modifier.size(width = CoverWidth, height = CoverHeight),
                crossfadeMillis = 0,
            )
            CoverImage(
                model = cover,
                contentDescription = null,
                modifier = Modifier.size(TachiTokens.LargeCover),
                crossfadeMillis = 0,
                shape = MaterialTheme.shapes.small,
            )
            SmallCover()
        }

        SpecimenRow("CoverTitle, CoverCaption") {
            Box {
                CoverImage(
                    model = cover,
                    contentDescription = null,
                    modifier = Modifier.size(width = CoverWidth, height = CoverHeight),
                    crossfadeMillis = 0,
                )
                CoverTitle(
                    title = "Blue Period",
                    author = "Tsubasa Yamaguchi",
                    modifier = Modifier.width(CoverWidth).align(Alignment.BottomStart),
                )
            }

            Column(modifier = Modifier.width(CoverWidth)) {
                CoverCaption(title = "Blue Period", author = "Tsubasa Yamaguchi")
                CoverCaption(title = "A title that takes two lines", author = "Left out")
            }
        }

        SpecimenRow("coverSelectionFrame with CoverSelectedMark") { PickedCover() }

        SpecimenRow("TachiCoverLabel, TachiCoverBadge with TachiCoverBadgeText") {
            TachiCoverLabel(text = "In library")
            TachiCoverLabel(text = "Duplicate", isDuplicate = true)
            TachiCoverBadge {
                TachiCoverBadgeText(
                    text = "12",
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier =
                        Modifier
                            .background(MaterialTheme.colorScheme.primary)
                            .padding(horizontal = TachiCoverBadgeDefaults.Padding),
                )
            }
        }

        SpecimenRow("TachiSourceIcon, IncognitoMark in an IncognitoScope") {
            TachiSourceIcon(name = "MangaDex", url = null)
            TachiSourceIcon(name = null, url = null, fallback = painterResource(R.drawable.ic_language_24dp))
            IncognitoScope(isIncognito = true) { IncognitoMark() }
        }
    }
}

@Composable
internal fun RowSection() {
    KitSection("Lists") {
        Specimen("TachiSectionTitle, TachiCardGroups, TachiWorkRow, TachiListItem, TachiGroupBreak, TachiGroupTitle") {
            TachiSectionTitle(title = "Section of a list", isFirst = true)
            TachiCardGroups {
                TachiWorkRow(
                    title = "Blue Period",
                    cover = { SmallCover() },
                    supportingContent = { Text("Chapter 12") },
                    trailingContent = { TachiCoverLabel(text = "In library") },
                    containerColor = tachiCardColor(),
                )
                TachiWorkRow(title = "Frieren", cover = { SmallCover() }, containerColor = tachiCardColor())
                TachiListItem(
                    headlineContent = { Text("A row") },
                    supportingContent = { Text("Its second line") },
                    trailingContent = { TachiSwitch(checked = true) },
                    colors = tachiItemColors(),
                )
                TachiGroupBreak()
                TachiGroupTitle(title = "Group inside the cards")
                TachiListItem(headlineContent = { Text("Another group") }, colors = tachiItemColors())
            }
        }

        SettingRows()

        Specimen("TachiSwipeRow") {
            TachiSwipeRow(onSwipe = {}, background = { _, _ -> }) {
                TachiListItem(headlineContent = { Text("Swipe me") }, colors = tachiItemColors())
            }
        }

        Specimen("TachiGlobalSearchRow, TachiTipCard") {
            TachiGlobalSearchRow(query = "Frieren", onClick = {})
            TachiTipCard(text = "What the page does not show", onDismiss = {})
        }

        Specimen("TachiCheckRow, TachiRadioRow, TachiSwitchRow") {
            TachiCheckRow(isChecked = true, onCheckedChange = {}) { Text("Check") }
            TachiRadioRow(isSelected = true, onClick = {}) { Text("Radio") }
            TachiSwitchRow(isChecked = true, onCheckedChange = {}) {
                Text(text = "Switch", modifier = Modifier.weight(1f))
            }
        }

        Specimen("TachiHeadingText") { TachiHeadingText(text = "A heading") }
        Specimen("TachiDivider") { TachiDivider() }
        Specimen("TachiVerticalDivider") {
            Row(modifier = Modifier.height(TachiTokens.Icon)) { TachiVerticalDivider() }
        }
    }
}

@Composable
private fun SettingRows() {
    Specimen("TachiSettingRow, TachiSettingTitle, TachiRestoreButton, TachiSettingInfo") {
        TachiCardGroups {
            TachiSettingRow(
                leadingContent = { Icon(imageVector = Icons.Default.Star, contentDescription = null) },
                supportingContent = { Text("What it does") },
                trailingContent = { TachiSwitch(checked = true) },
            ) {
                Text("A setting")
            }

            TachiSettingRow(
                supportingContent = { Text("The value in use", color = MaterialTheme.colorScheme.primary) },
                trailingContent = { TachiRestoreButton(defaultLabel = "On", onRestore = {}) },
            ) {
                TachiSettingTitle(title = "A changed setting", isModified = true)
            }

            TachiSettingInfo(text = "A note about the settings over it")
        }
    }
}

@Composable
internal fun SettingsSection() {
    KitSection("Settings") {
        Specimen("TachiSettingsGroup") {
            TachiSettingsGroup(
                items =
                    listOf(
                        TachiSettingsItem.Switch(
                            label = "Keep screen on",
                            subtitle = "While a chapter is open",
                            isChecked = true,
                            onCheckedChange = {},
                        ),
                        TachiSettingsItem.Switch(
                            label = "Unavailable",
                            isChecked = false,
                            onCheckedChange = {},
                            isEnabled = false,
                        ),
                        TachiSettingsItem.Menu(
                            label = "Rotation",
                            options = listOf("Free", "Locked"),
                            selected = 0,
                            onSelect = {},
                        ),
                    ),
            )
        }

        FoldSpecimen()

        Specimen("TachiStepperRow, TachiChoiceRow, TachiValueRow, TachiOptionalRows, TachiFoldRow with TachiFoldRows") {
            TachiCardGroups(margin = 0.dp) {
                TachiStepperRow(
                    label = "Text size",
                    value = 18,
                    range = 12..36,
                    valueText = "18 sp",
                    onValueChange = {},
                )
                TachiChoiceRow(label = "Font", options = listOf("Serif"), selected = 0, onSelect = {})
                TachiOptionalRows(isVisible = true) {
                    TachiValueRow(label = "Font file", value = "Serif.ttf", onClick = {})
                }

                TachiGroupBreak()
                TachiFoldRow(label = "Auto-scroll", summary = "Speed 1", isExpanded = true, onExpandedChange = {})
                TachiFoldRows(isExpanded = true) {
                    TachiStepperRow(label = "Speed", value = 1, range = 1..9, valueText = "1", onValueChange = {})
                }

                TachiGroupBreak()
                TachiValueRow(label = "All settings", value = null, onClick = {})
            }
        }

        Specimen("TachiChoiceButtons") {
            TachiChoiceButtons(
                title = "Direction",
                options = listOf("Left to right", "Vertical"),
                selected = 0,
                onSelect = {},
            )
        }
    }
}

@Composable
private fun FoldSpecimen() {
    Specimen(
        "TachiFoldTitle, TachiFoldCountRow, TachiCompactRow in TachiCardDepth, TachiStackedCovers, " +
            "TachiFoldArrow",
    ) {
        TachiFoldTitle(title = "Installed", count = 12, isExpanded = true, onExpandedChange = {}) {
            RefreshButton()
        }

        TachiCardGroups(margin = 0.dp) {
            TachiFoldCountRow(
                label = "English",
                count = 48,
                isExpanded = true,
                onExpandedChange = {},
                modifier = Modifier.tachiCard(),
            )
            TachiCardDepth {
                TachiCompactRow(
                    title = "MangaDex",
                    summary = "English",
                    icon = { TachiSourceIcon(name = "MangaDex", url = null, size = TachiSourceIconSize) },
                    modifier = Modifier.tachiCard(),
                ) {
                    TachiStackedCovers(covers = listOf(null, null, null))
                    TachiFoldArrow(isExpanded = false)
                }
            }
        }
    }
}

@Composable
internal fun CardSection() {
    KitSection("Cards") {
        SpecimenRow("TachiCard, TachiOutlinedCard") {
            TachiCard { Text(text = "Card", modifier = Modifier.padding(CardPadding)) }
            TachiOutlinedCard { Text(text = "Outlined", modifier = Modifier.padding(CardPadding)) }
        }

        Specimen("TachiSearchCard") {
            TachiSearchCard {
                Row(modifier = Modifier.padding(CardPadding), horizontalArrangement = Arrangement.spacedBy(RowGap)) {
                    Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    Text("Search the library")
                }
            }
        }
    }
}

@Composable
private fun PickedCover() {
    Box(modifier = Modifier.coverSelectionFrame(isSelected = true).padding(PickedFrame)) {
        CoverImage(
            model = remember { showcaseBitmap() },
            contentDescription = null,
            modifier = Modifier.size(width = CoverWidth, height = CoverHeight),
            crossfadeMillis = 0,
        )
        CoverSelectedMark(isSelected = true)
    }
}

@Composable
internal fun SelectionSection() {
    KitSection("Selection") {
        Specimen("TachiSelectionBar") {
            // It draws nothing: it is the bar on the page that keeps Android from drawing a strip under its buttons.
            NavigationBarStripEffect()

            TachiSelectionBar(
                count = 3,
                label = { count -> "$count selected" },
                closeDescription = "Close",
                onClose = {},
                actions = { TachiIconButton(icon = Icons.Default.Delete, contentDescription = null, onClick = {}) },
            )
        }

        Specimen("TachiSelectionTopBar, TachiSelectionCount") {
            TachiSelectionTopBar(
                title = { TachiSelectionCount(count = 3, label = { count -> "$count selected" }) },
                onClose = {},
                onSelectAll = {},
                onInvert = {},
            )
        }

        Specimen("TachiSelectionSwap with TachiSelectionRow") {
            TachiSelectionSwap(
                selectionRow = {
                    TachiSelectionRow(
                        count = 3,
                        label = { count -> "$count selected" },
                        onClose = {},
                        onSelectAll = {},
                        onInvert = {},
                    )
                },
            ) {}

            // It draws nothing: it opens the system's share sheet.
            ShareTextEffect(text = null, onDone = {})
        }

        SpecimenRow("TachiSelectionPicks") { TachiSelectionPicks(onSelectAll = {}, onInvert = {}) }
        Specimen("TachiSelectionActions") { TachiSelectionActions(actions = kitActions(), menu = { _, _ -> }) }
    }
}

@Composable
internal fun BarSection() {
    KitSection("Bars and pages") {
        Specimen("TachiTopBar") {
            TachiTopBar(title = "Title", navigationIcon = { BackButton() }, actions = { RefreshButton() })
        }

        Specimen("TachiSheetHeader") { TachiSheetHeader(title = "Sheet title", actions = { RefreshButton() }) }
        Specimen("TachiCollapsingTitle") {
            TachiCollapsingTitle(title = "Library", scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior())
        }

        Specimen("TachiTabHeader") {
            TachiTabHeader(
                title = "Recents",
                scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(),
                actions = { RefreshButton() },
            ) { place ->
                TachiSearchBar(
                    field = rememberTextFieldState(),
                    hint = "Search recents",
                    clearLabel = "Clear",
                    onSearch = {},
                    modifier = place,
                    actions = { RefreshButton() },
                )
            }
        }

        SpecimenRow("SearchLeadingIcon") {
            SearchLeadingIcon(isActive = false, onClose = {}, onOpen = {})
            SearchLeadingIcon(isActive = true, onClose = {}, onOpen = {})
        }

        Specimen("TachiDrawer with TachiActivityStrip, TachiDrawerArrow") {
            Box(modifier = Modifier.height(ScreenHeight)) { DrawerSample() }
        }

        Specimen("TachiLargeScaffold") { Box(modifier = Modifier.height(ScreenHeight)) { LargeScaffoldSample() } }

        Specimen("TachiSearchPageScaffold with TachiFloatingSwitch") {
            Box(modifier = Modifier.height(ScreenHeight)) { SearchPageSample() }
        }

        Specimen("TachiScaffold with TachiSnackbarHost") { ScaffoldSample() }
    }
}

@Composable
private fun LargeScaffoldSample() {
    TachiLargeScaffold(title = "Large title", navigationIcon = { BackButton() }) { padding ->
        Text(text = "Content", modifier = Modifier.padding(padding).padding(CardPadding))
    }
}

@Composable
private fun SearchPageSample() {
    TachiSearchPageScaffold(
        title = "Page title",
        navigationIcon = { BackButton() },
        card = { place ->
            TachiSearchBar(
                field = rememberTextFieldState(),
                hint = "Search the page",
                clearLabel = "Clear",
                onSearch = {},
                modifier = place,
            )
        },
        actions = { RefreshButton() },
    ) { padding ->
        Box(modifier = Modifier.padding(padding).padding(CardPadding)) {
            TachiFloatingSwitch(
                options =
                    listOf(
                        TachiSwitchOption(label = "One", icon = rememberVectorPainter(Icons.Default.Check), tag = "1"),
                        TachiSwitchOption(label = "Two", icon = rememberVectorPainter(Icons.Default.Close), tag = "2"),
                    ),
                selectedIndex = 0,
                onSelect = {},
            )
        }
    }
}

@Composable
private fun DrawerSample() {
    TachiDrawer(
        state = rememberTachiDrawerState(TachiDrawerStage.OPEN),
        strip = {
            TachiActivityStrip(
                text = "Updating Bato.to",
                count = "1 of 2",
                bar = { TachiLinearProgress(modifier = Modifier.fillMaxSize(), progress = { PROGRESS }) },
            ) {
                TachiDrawerArrow(isOpen = true)
            }
        },
    ) {
        TachiSectionTitle(title = "English", isFirst = true)
    }
}

@Composable
internal fun FieldSection() {
    KitSection("Fields") {
        Specimen("TachiTextField, TachiPasswordField") {
            TachiTextField(value = "Reading", onValueChange = {}, label = { Text("Category") })
            TachiTextField(
                value = "Reading",
                onValueChange = {},
                label = { Text("Category") },
                supportingText = { Text("This name is taken") },
                isError = true,
            )
            TachiPasswordField(state = rememberTextFieldState("secret"), label = { Text("Password") })
        }

        Specimen("TachiBarField, TachiBarSearchInput") {
            TachiBarField(value = "", onValueChange = {}, placeholder = { Text("Text in a bar") })
            TachiBarSearchInput(
                state = rememberTextFieldState(),
                onSearch = {},
                hint = { Text("Search in a bar") },
            )
        }
    }
}

@Composable
internal fun TabSection() {
    KitSection("Tabs") {
        Specimen("TachiTabRow with TachiTab, TachiSheetPages") {
            TachiTabRow(selectedTabIndex = 0) {
                TachiTab(selected = true, onClick = {}, label = "Filter")
                TachiTab(selected = false, onClick = {}, label = "Sort")
            }

            TachiSheetPages(state = "Filter", pageOf = { page -> page }) { page ->
                Text(text = "The $page page", modifier = Modifier.padding(CardPadding))
            }
        }
    }
}

@Composable
internal fun StateSection() {
    KitSection("States") {
        Specimen("EmptyState") {
            EmptyState(
                title = "Library is empty",
                message = "Add series from Browse",
                actionLabel = "Browse",
                onAction = {},
            )
        }

        Specimen("ErrorState") {
            ErrorState(title = "Could not load", message = "Check your connection", onRetry = {})
        }

        Specimen("LoadingState, DelayedLoadingState") {
            LoadingState(label = "Loading")
            DelayedLoadingState(label = "Loading, after a moment")
        }

        Specimen("NovelLowContrastText") { NovelLowContrastText() }
    }
}

@Composable
private fun toggleShapes() =
    ToggleButtonShapes(
        shape = ToggleButtonDefaults.shape,
        pressedShape = ToggleButtonDefaults.pressedShape,
        checkedShape = ToggleButtonDefaults.checkedShape,
    )

@Composable
private fun ScaffoldSample() {
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(snackbar) { snackbar.showSnackbar(message = "Marked as read", actionLabel = "Undo") }

    Box(modifier = Modifier.height(ScreenHeight).background(MaterialTheme.colorScheme.surface)) {
        TachiScaffold(
            topBar = { TachiTopBar(title = "Page") },
            snackbarHost = { TachiSnackbarHost(hostState = snackbar) },
            floatingActionButton = { Fab(isExpanded = true) },
        ) { padding ->
            Column(modifier = Modifier.padding(padding).padding(CardPadding)) { Text("Content") }
        }
    }
}

@Composable
private fun Fab(
    isExpanded: Boolean,
    isSecondary: Boolean = false,
) {
    TachiExtendedFab(
        expanded = isExpanded,
        onClick = {},
        label = "Resume",
        description = "Resume",
        isSecondary = isSecondary,
    ) {
        Icon(imageVector = Icons.Default.PlayArrow, contentDescription = null)
    }
}

@Composable
private fun kitActions(): List<ConnectedAction> =
    listOf(
        ConnectedAction(icon = rememberVectorPainter(Icons.Default.Refresh), label = "Update", onClick = {}),
        ConnectedAction(icon = rememberVectorPainter(Icons.Default.Delete), label = "Remove", onClick = {}),
    )

@Composable
private fun SmallCover() {
    CoverImage(
        model = remember { showcaseBitmap() },
        contentDescription = null,
        modifier = Modifier.size(TachiTokens.SmallCover),
        crossfadeMillis = 0,
        shape = MaterialTheme.shapes.small,
    )
}

@Composable
private fun KitIcon() {
    Icon(imageVector = Icons.Default.Star, contentDescription = null)
}

@Composable
private fun BackButton() {
    TachiIconButton(icon = Icons.AutoMirrored.Default.ArrowBack, contentDescription = null, onClick = {})
}

@Composable
private fun RefreshButton() {
    TachiIconButton(icon = Icons.Default.Refresh, contentDescription = null, onClick = {})
}
