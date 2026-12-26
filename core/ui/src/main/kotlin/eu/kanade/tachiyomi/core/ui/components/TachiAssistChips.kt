package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.AssistChip
import androidx.compose.material3.SuggestionChip
import androidx.compose.runtime.Composable
import androidx.compose.runtime.NonRestartableComposable
import androidx.compose.ui.Modifier

/** The app's chip for an action on what is beside it, such as adding a tag. */
@NonRestartableComposable
@Composable
fun TachiAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    AssistChip(
        onClick = onClick,
        label = { ProvideChipLabelStyle(content = label) },
        modifier = modifier,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}

/** The app's chip that offers a value to take, such as a recent search. */
@NonRestartableComposable
@Composable
fun TachiSuggestionChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    icon: (@Composable () -> Unit)? = null,
) {
    SuggestionChip(
        onClick = onClick,
        label = { ProvideChipLabelStyle(content = label) },
        modifier = modifier,
        icon = icon,
    )
}
