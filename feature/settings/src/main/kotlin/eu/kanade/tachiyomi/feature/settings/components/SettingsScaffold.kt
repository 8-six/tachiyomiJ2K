package eu.kanade.tachiyomi.feature.settings.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiLargeScaffold

/** A settings page: [TachiLargeScaffold] with the settings back button. */
@Suppress("LongParameterList") // The slots of the large scaffold.
@Composable
internal fun SettingsScaffold(
    @StringRes titleRes: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
    snackbarHost: @Composable () -> Unit = {},
    isBarTinted: Boolean = true,
    content: @Composable (PaddingValues) -> Unit,
) {
    TachiLargeScaffold(
        title = stringResource(titleRes),
        navigationIcon = { SettingsBackButton(onBack = onBack) },
        modifier = modifier,
        actions = actions,
        snackbarHost = snackbarHost,
        isBarTinted = isBarTinted,
        content = content,
    )
}
