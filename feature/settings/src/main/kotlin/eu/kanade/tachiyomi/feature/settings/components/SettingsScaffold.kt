package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold

/** A settings page: [TachiLargeScaffold] with the settings back button. */
@Composable
internal fun SettingsScaffold(
    @StringRes titleRes: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHost: @Composable () -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    TachiLargeScaffold(
        title = stringResource(titleRes),
        navigationIcon = { SettingsBackButton(onBack = onBack) },
        modifier = modifier,
        snackbarHost = snackbarHost,
        content = content,
    )
}
