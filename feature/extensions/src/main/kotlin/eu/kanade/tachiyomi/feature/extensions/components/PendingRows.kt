package eu.kanade.tachiyomi.feature.extensions.components

import android.icu.text.ListFormatter
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.core.ui.components.tachiCardColor
import eu.kanade.tachiyomi.core.ui.components.tachiFold
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionInfo
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource
import java.util.Locale
import eu.kanade.tachiyomi.core.ui.R as UiR

const val EXTENSIONS_UPDATES_TAG = "extensions_updates"
const val EXTENSIONS_UPDATE_ALL_TAG = "extensions_update_all"
const val EXTENSION_MISSING_TAG = "extension_missing_"

// Two icons that overlap in the room of one.
private val BackIcon = 22.dp
private val FrontIcon = 20.dp
private val FrontEdge = 2.dp

/** The updates on one row, which opens to show each, with the button that runs or cancels them all. */
@Suppress("LongParameterList", "UnstableCollections") // The list is built once; the rest is its state and actions.
@Composable
internal fun UpdatesRow(
    updates: List<ExtensionInfo>,
    isUpdating: Boolean,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onUpdateAll: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCompactRow(
        title = pluralStringResource(id = R.plurals.extensions_updates_count, count = updates.size, updates.size),
        summary = updates.map { update -> update.name }.joined(LocalConfiguration.current.locales[0]),
        icon = { StackedIcons(front = updates.first(), back = updates.getOrNull(1)) },
        modifier =
            modifier
                .tachiFold(isExpanded = isExpanded, onExpandedChange = onExpandedChange)
                .testTag(EXTENSIONS_UPDATES_TAG),
    ) {
        RowButton(
            label = stringResource(if (isUpdating) UiR.string.ui_cancel else R.string.extensions_update),
            onClick = if (isUpdating) onCancel else onUpdateAll,
            modifier = Modifier.testTag(EXTENSIONS_UPDATE_ALL_TAG),
        )
    }
}

/** A source the library needs and the device does not have; its works can move to another one. */
@Composable
internal fun MissingSourceRow(
    source: MissingSource,
    onMigrate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCompactRow(
        title = source.name,
        summary = pluralStringResource(id = R.plurals.extensions_missing, count = source.works.size, source.works.size),
        icon = { TachiSourceIcon(name = source.name, url = source.iconUrl, size = TachiSourceIconSize) },
        modifier = modifier.testTag(EXTENSION_MISSING_TAG + source.id),
        isProblem = true,
    ) {
        RowButton(label = stringResource(R.string.extensions_migrate), onClick = onMigrate)
    }
}

@Composable
private fun StackedIcons(
    front: ExtensionInfo,
    back: ExtensionInfo?,
) {
    if (back == null) {
        TachiSourceIcon(name = front.name, url = front.iconUrl, size = TachiSourceIconSize)
    } else {
        Box(modifier = Modifier.size(TachiSourceIconSize)) {
            TachiSourceIcon(name = back.name, url = back.iconUrl, size = BackIcon)
            // The color of the card around the one in front cuts it out of the one behind.
            Box(
                modifier =
                    Modifier
                        .align(Alignment.BottomEnd)
                        .background(color = tachiCardColor(), shape = MaterialTheme.shapes.medium)
                        .padding(FrontEdge),
            ) {
                TachiSourceIcon(name = front.name, url = front.iconUrl, size = FrontIcon)
            }
        }
    }
}

private fun List<String>.joined(locale: Locale): String = ListFormatter.getInstance(locale).format(this)
