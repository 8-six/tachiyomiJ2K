package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.window.DialogProperties

/**
 * The app's alert dialog, the one place for its shape: the theme's largest corner. Material lays out the padding and
 * puts [dismissButton] before [confirmButton].
 * Title, text and both actions stay slots, as in Material.
 */
@Suppress("LongParameterList")
@Composable
fun TachiAlertDialog(
    onDismissRequest: () -> Unit,
    title: @Composable () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    text: @Composable (() -> Unit)? = null,
    dismissButton: @Composable (() -> Unit)? = null,
    properties: DialogProperties = DialogProperties(),
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier,
        dismissButton = dismissButton,
        title = title,
        text = text?.let { slot -> { TopCardDepth(content = slot) } },
        shape = MaterialTheme.shapes.extraLarge,
        properties = properties,
    )
}
