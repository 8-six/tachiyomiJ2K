package eu.kanade.tachiyomi.feature.browse.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.feature.browse.R

/** The top bar of the screens Browse opens: a title and back. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun BrowseBackTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        title = title,
        navigationIcon = {
            TachiIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.browse_back),
                onClick = onBack,
            )
        },
        modifier = modifier,
    )
}
