package eu.kanade.tachiyomi.feature.recents.screens

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.res.vectorResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.feature.recents.R

/** The display options button in a Recents screen's search bar. */
@Composable
internal fun RecentsOptionsButton(onClick: () -> Unit) {
    TachiIconButton(
        icon = ImageVector.vectorResource(R.drawable.ic_tune_24dp),
        contentDescription = stringResource(R.string.recents_display_options),
        onClick = onClick,
    )
}
