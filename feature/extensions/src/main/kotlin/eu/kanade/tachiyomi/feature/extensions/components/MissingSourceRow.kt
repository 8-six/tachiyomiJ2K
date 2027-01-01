package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiCompactRow
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIcon
import eu.kanade.tachiyomi.core.ui.components.TachiSourceIconSize
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.MissingSource

const val EXTENSION_MISSING_TAG = "extension_missing_"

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
