package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

private val DialogMargin = 24.dp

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
    // Some phones, such as those on One UI, let a dialog take the whole width of the window.
    val widest = LocalWindowInfo.current.containerDpSize.width - DialogMargin * 2

    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = confirmButton,
        modifier = modifier.widthIn(max = widest),
        dismissButton = dismissButton,
        title = title,
        text = text?.let { slot -> { TopCardDepth(content = slot) } },
        shape = MaterialTheme.shapes.extraLarge,
        properties = properties,
    )
}
