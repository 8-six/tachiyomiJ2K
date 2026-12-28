package eu.kanade.tachiyomi.feature.more.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiIconButton
import eu.kanade.tachiyomi.core.ui.components.TachiTopBar
import eu.kanade.tachiyomi.core.ui.R as UiR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MoreTopBar(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiTopBar(
        title = title,
        navigationIcon = { MoreBackButton(onBack = onBack) },
        modifier = modifier,
    )
}

@Composable
internal fun MoreBackButton(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiIconButton(
        icon = Icons.AutoMirrored.Filled.ArrowBack,
        contentDescription = stringResource(UiR.string.ui_back),
        onClick = onBack,
        modifier = modifier,
    )
}
