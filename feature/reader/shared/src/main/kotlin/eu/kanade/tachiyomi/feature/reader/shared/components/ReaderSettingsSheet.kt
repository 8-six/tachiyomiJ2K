package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SheetState
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiModalBottomSheet
import eu.kanade.tachiyomi.core.ui.components.TachiPrimaryTabs
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.feature.reader.shared.R

const val READER_SETTINGS_TAG = "reader_settings"

private val ShortWindowHeight = 480.dp

/** The settings sheet of both readers, over a [ReaderSettingsPanel]. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReaderSettingsSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    TachiModalBottomSheet(
        sheetState = settingsSheetState(),
        onDismissRequest = onDismiss,
        modifier = modifier,
        content = content,
    )
}

/** The title with the way to every reader setting, then [tabs]; each keeps its own place. */
@Suppress("UnstableCollections") // Lists are allowlisted as stable in config/compose-stability.conf.
@Composable
fun ReaderSettingsPanel(
    tabs: List<String>,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(tab: Int) -> Unit,
) {
    val spacing = LocalTachiSpacing.current
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val scrolls = List(tabs.size) { rememberScrollState() }

    Column(modifier = modifier.testTag(READER_SETTINGS_TAG)) {
        TachiSheetHeader(title = stringResource(R.string.reader_settings), edge = spacing.large) {
            TachiIconButton(
                icon = Icons.Outlined.Settings,
                contentDescription = stringResource(R.string.reader_more_settings),
                onClick = onOpenSettings,
            )
        }

        // The sheet's own colour shows through; the row's default paints a band over it.
        TachiPrimaryTabs(
            tabs = tabs.map { title -> TachiTab(title = title) },
            selectedIndex = selected,
            onSelect = { selected = it },
            containerColor = Color.Transparent,
        )
        key(selected) {
            Column(modifier = Modifier.verticalScroll(scrolls[selected]).padding(bottom = spacing.large)) {
                content(selected)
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
