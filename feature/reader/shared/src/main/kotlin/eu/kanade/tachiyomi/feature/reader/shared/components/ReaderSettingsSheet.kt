package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiPrimaryTabs
import eu.kanade.tachiyomi.core.ui.components.TachiSheetHeader
import eu.kanade.tachiyomi.core.ui.components.TachiTab
import eu.kanade.tachiyomi.feature.reader.shared.R

const val READER_SETTINGS_TAG = "reader_settings"

/** The settings sheet of both readers, over a [ReaderSettingsPanel]. */
@NonRestartableComposable
@Composable
fun ReaderSettingsSheet(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    ReaderSheet(onDismiss = onDismiss, modifier = modifier, content = content)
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
