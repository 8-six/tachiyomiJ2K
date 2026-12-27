package eu.kanade.tachiyomi.feature.manga.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import eu.kanade.tachiyomi.core.ui.components.TachiCheckbox
import eu.kanade.tachiyomi.core.ui.components.TachiMenuItem

/** An entry of a menu that turns something on or off, and leaves the menu open. */
@Composable
internal fun MenuCheckItem(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    TachiMenuItem(
        text = { Text(label) },
        trailingIcon = { TachiCheckbox(checked = isChecked) },
        onClick = { onChange(!isChecked) },
        modifier =
            Modifier.semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(isChecked)
            },
    )
}
