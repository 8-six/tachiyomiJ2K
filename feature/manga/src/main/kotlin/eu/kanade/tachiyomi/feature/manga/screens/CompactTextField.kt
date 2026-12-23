package eu.kanade.tachiyomi.feature.manga.screens

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens

private val FieldPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 10.dp)

/** Material's outlined field at the touch target's height instead of 56 dp, with J2K's 14 sp text. */
@Suppress("LongParameterList") // A text field's own inputs.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompactTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    isReadOnly: Boolean = false,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    trailingIcon: (@Composable () -> Unit)? = null,
    supportingText: (@Composable () -> Unit)? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val scheme = MaterialTheme.colorScheme

    BasicTextField(
        state = state,
        readOnly = isReadOnly,
        lineLimits = lineLimits,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = scheme.onSurface),
        cursorBrush = SolidColor(scheme.primary),
        keyboardOptions = keyboardOptions,
        onKeyboardAction = onKeyboardAction,
        interactionSource = interactions,
        modifier =
            modifier
                // The label reads with its field, as Material's own fields merge it.
                .semantics(mergeDescendants = true) {}
                .fillMaxWidth()
                .defaultMinSize(minHeight = TachiTokens.TouchTarget),
        decorator =
            OutlinedTextFieldDefaults.decorator(
                state = state,
                enabled = true,
                lineLimits = lineLimits,
                outputTransformation = null,
                interactionSource = interactions,
                label = { Text(label) },
                trailingIcon = trailingIcon,
                supportingText = supportingText,
                contentPadding = FieldPadding,
            ),
    )
}
