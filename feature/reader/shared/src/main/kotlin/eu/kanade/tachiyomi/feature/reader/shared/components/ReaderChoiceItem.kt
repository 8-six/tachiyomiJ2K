package eu.kanade.tachiyomi.feature.reader.shared.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem

/** One choice of a shortcut's menu, checked while it is the one in use. */
@Composable
fun ReaderChoiceItem(
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiMenuItem(
        text = { Text(text = label) },
        onClick = onClick,
        modifier = modifier,
        trailingIcon = {
            if (isSelected) Icon(imageVector = Icons.Filled.Check, contentDescription = null)
        },
    )
}
