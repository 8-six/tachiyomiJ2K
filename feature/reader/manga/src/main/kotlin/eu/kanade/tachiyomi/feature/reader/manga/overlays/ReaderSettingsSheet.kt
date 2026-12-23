package eu.kanade.tachiyomi.feature.reader.manga.overlays

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiPrimaryTabs
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.feature.reader.manga.R
import eu.kanade.tachiyomi.feature.reader.manga.components.labelRes
import eu.kanade.tachiyomi.feature.reader.manga.state.ImageSettingChange
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderEvent
import eu.kanade.tachiyomi.feature.reader.manga.state.MangaReaderSettings
import eu.kanade.tachiyomi.feature.reader.manga.state.PageLayout
import eu.kanade.tachiyomi.feature.reader.manga.state.PageScale
import eu.kanade.tachiyomi.feature.reader.manga.state.ReadingMode
import eu.kanade.tachiyomi.feature.reader.manga.state.ZoomStart
import eu.kanade.tachiyomi.feature.reader.shared.ReaderOrientation
import eu.kanade.tachiyomi.feature.reader.shared.labelRes
import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.R as SharedR

const val MANGA_READER_SETTINGS_TAG = "manga_reader_settings"

private val ShortWindowHeight = 480.dp

/** J2K's three tabs: the general choices, the settings of the viewer in use and the filter. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ReaderSettingsSheet(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    lutProblem: CubeLutProblem?,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isPaged = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode).isPaged
    val viewerTitle = if (isPaged) R.string.manga_reader_paged else R.string.manga_reader_mode_webtoon
    val tabs =
        listOf(
            TachiTab(title = stringResource(R.string.manga_reader_general)),
            TachiTab(title = stringResource(viewerTitle)),
            TachiTab(title = stringResource(R.string.manga_reader_filter)),
        )
    var selected by rememberSaveable { mutableIntStateOf(0) }
    // Each tab keeps its own place.
    val scrolls = List(tabs.size) { rememberScrollState() }

    TachiModalBottomSheet(
        sheetState = settingsSheetState(),
        onDismissRequest = { onEvent(MangaReaderEvent.SettingsSheetVisibilityChanged(isVisible = false)) },
        modifier = modifier.testTag(MANGA_READER_SETTINGS_TAG),
    ) {
        // The sheet's own colour shows through; the row's default paints a band over it.
        TachiPrimaryTabs(
            tabs = tabs,
            selectedIndex = selected,
            onSelect = { selected = it },
            containerColor = Color.Transparent,
        )
        key(selected) {
            Column(
                modifier =
                    Modifier
                        .verticalScroll(scrolls[selected])
                        .padding(vertical = LocalTachiSpacing.current.small),
            ) {
                when (selected) {
                    0 -> {
                        GeneralTab(viewerFlags = viewerFlags, settings = settings, onEvent = onEvent)
                    }

                    1 -> {
                        ImageSettings(viewerFlags = viewerFlags, settings = settings, onEvent = onEvent)
                        ViewerDisplaySettings(viewerFlags = viewerFlags, settings = settings, onEvent = onEvent)
                    }

                    else -> {
                        ReaderFilterSettings(
                            settings = settings,
                            lutProblem = lutProblem,
                            onChange = { change -> onEvent(MangaReaderEvent.ColorSettingChanged(change)) },
                            onLutFilePick = { uri -> onEvent(MangaReaderEvent.LutFileChosen(uri)) },
                        )
                    }
                }
            }
        }
    }
}

// As J2K's sheet, it opens in full on a short window, where half of it would show little more than the tabs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun settingsSheetState(): SheetState {
    val height =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.height
                .toDp()
        }

    val half = setOf(SheetValue.PartiallyExpanded).takeIf { height >= ShortWindowHeight }.orEmpty()

    return rememberBottomSheetState(
        initialValue = SheetValue.Hidden,
        enabledValues = half + SheetValue.Hidden + SheetValue.Expanded,
    )
}

// The work's own reading mode and rotation, then what holds for every work.
@Composable
private fun GeneralTab(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SeriesChoices(viewerFlags = viewerFlags, onEvent = onEvent)
        GeneralSettings(settings = settings, onEvent = onEvent)
        ReaderAutomationSettings(settings = settings, onChange = { change ->
            onEvent(MangaReaderEvent.AutomationSettingChanged(change))
        })
    }
}

@Composable
private fun SeriesChoices(
    viewerFlags: Int,
    onEvent: (MangaReaderEvent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val mode = ReadingMode.fromFlag(viewerFlags)
    val orientation = ReaderOrientation.fromFlag(viewerFlags)
    val defaultLabel = stringResource(R.string.manga_reader_default)

    Column(modifier = modifier) {
        SheetHeading(text = stringResource(R.string.manga_reader_for_this_series), isTitle = true)
        SheetHeading(text = stringResource(R.string.manga_reader_reading_mode))
        Column(modifier = Modifier.selectableGroup()) {
            OptionRow(
                label = defaultLabel,
                isSelected = mode == null,
                onClick = { onEvent(MangaReaderEvent.ReadingModeSelected(null)) },
            )
            ReadingMode.entries.forEach { option ->
                OptionRow(
                    label = stringResource(option.labelRes()),
                    isSelected = option == mode,
                    onClick = { onEvent(MangaReaderEvent.ReadingModeSelected(option)) },
                )
            }
        }

        SheetHeading(text = stringResource(SharedR.string.reader_rotation))
        Column(modifier = Modifier.selectableGroup()) {
            OptionRow(
                label = defaultLabel,
                isSelected = orientation == null,
                onClick = { onEvent(MangaReaderEvent.OrientationSelected(null)) },
            )
            ReaderOrientation.entries.forEach { option ->
                OptionRow(
                    label = stringResource(option.labelRes()),
                    isSelected = option == orientation,
                    onClick = { onEvent(MangaReaderEvent.OrientationSelected(option)) },
                )
            }
        }
    }
}

// As in J2K, the sheet shows the image settings of the viewer in use.
@Composable
private fun ImageSettings(
    viewerFlags: Int,
    settings: MangaReaderSettings,
    onEvent: (MangaReaderEvent) -> Unit,
) {
    val shownMode = ReadingMode.resolve(viewerFlags = viewerFlags, defaultMode = settings.defaultReadingMode)
    val onImageChange = { change: ImageSettingChange -> onEvent(MangaReaderEvent.ImageSettingChanged(change)) }

    if (shownMode.isPaged) {
        PagedImageSettings(settings = settings, onChange = onImageChange)
    } else {
        WebtoonImageSettings(
            settings = settings,
            hasGaps = shownMode == ReadingMode.CONTINUOUS_VERTICAL,
            onChange = onImageChange,
        )
    }
}

@Composable
private fun PagedImageSettings(
    settings: MangaReaderSettings,
    onChange: (ImageSettingChange) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        SheetHeading(text = stringResource(R.string.manga_reader_page_layout))
        Column(modifier = Modifier.selectableGroup()) {
            PageLayout.entries.forEach { option ->
                OptionRow(
                    label = stringResource(option.labelRes()),
                    isSelected = option == settings.pageLayout,
                    onClick = { onChange(ImageSettingChange.Layout(option)) },
                )
            }
        }

        SwitchRow(
            label = stringResource(R.string.manga_reader_invert_double_pages),
            isChecked = settings.isDoublePageInverted,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.DoublePagesInverted(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_split_wide_pages),
            isChecked = settings.isWidePageSplit,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.WidePagesSplit(isChecked)) },
        )
        SwitchRow(
            label = stringResource(R.string.manga_reader_crop_borders),
            isChecked = settings.isBorderCropped,
            onCheckedChange = { isChecked -> onChange(ImageSettingChange.BordersCropped(isChecked)) },
        )
        SheetHeading(text = stringResource(R.string.manga_reader_scale_type))
        Column(modifier = Modifier.selectableGroup()) {
            PageScale.entries.forEach { option ->
                OptionRow(
                    label = stringResource(option.labelRes()),
                    isSelected = option == settings.pageScale,
                    onClick = { onChange(ImageSettingChange.Scale(option)) },
                )
            }
        }

        SheetHeading(text = stringResource(R.string.manga_reader_zoom_start))
        Column(modifier = Modifier.selectableGroup()) {
            ZoomStart.entries.forEach { option ->
                OptionRow(
                    label = stringResource(option.labelRes()),
                    isSelected = option == settings.zoomStart,
                    onClick = { onChange(ImageSettingChange.Start(option)) },
                )
            }
        }
    }
}

@Composable
internal fun SwitchRow(
    label: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .toggleable(value = isChecked, onValueChange = onCheckedChange, role = Role.Switch)
                .padding(horizontal = spacing.large),
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        Switch(checked = isChecked, onCheckedChange = null)
    }
}

@Composable
internal fun SheetHeading(
    text: String,
    modifier: Modifier = Modifier,
    isTitle: Boolean = false,
) {
    val spacing = LocalTachiSpacing.current

    Text(
        text = text,
        modifier = modifier.padding(start = spacing.large, top = spacing.small, end = spacing.large),
        style = if (isTitle) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
        color = if (isTitle) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.primary,
    )
}

@Composable
internal fun OptionRow(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spacing = LocalTachiSpacing.current

    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .sizeIn(minHeight = TachiTokens.TouchTarget)
                .selectable(selected = isSelected, onClick = onClick, role = Role.RadioButton)
                .padding(horizontal = spacing.large),
        horizontalArrangement = Arrangement.spacedBy(spacing.medium),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = isSelected, onClick = null)
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
