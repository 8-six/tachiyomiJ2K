package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.scaled
import eu.kanade.tachiyomi.core.ui.R
import kotlinx.coroutines.flow.drop

// The search card of the main tabs, at J2K's height; Material's text field is never lower than 56 dp.
private val FieldHeight = 44.dp

// Search field exposes its query, placeholder and clear-action label together.
@Suppress("LongParameterList")
@Composable
fun TachiSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    clearContentDescription: String? = null,
    enabled: Boolean = true,
) {
    val field = rememberSyncedFieldState(query = query, onQueryChange = onQueryChange)
    val clearDescription = clearContentDescription ?: stringResource(R.string.ui_clear_search)
    val scheme = MaterialTheme.colorScheme
    val style = MaterialTheme.typography.bodyLarge

    BasicTextField(
        state = field,
        modifier = modifier.fillMaxWidth(),
        enabled = enabled,
        textStyle = style.copy(color = scheme.onSurface),
        lineLimits = TextFieldLineLimits.SingleLine,
        cursorBrush = SolidColor(scheme.primary),
        decorator = { innerTextField ->
            Row(
                modifier =
                    Modifier
                        .background(color = scheme.surfaceContainerHigh, shape = CircleShape)
                        .heightIn(min = FieldHeight)
                        .padding(start = scaled(14.dp), end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Search,
                    contentDescription = null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(TachiTokens.Icon),
                )
                Box(modifier = Modifier.weight(1f).padding(horizontal = scaled(12.dp))) {
                    if (field.text.isEmpty()) {
                        Text(
                            text = placeholder,
                            style = style,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    innerTextField()
                }

                if (field.text.isNotEmpty()) {
                    TachiIconButton(
                        icon = Icons.Default.Clear,
                        contentDescription = clearDescription,
                        onClick = { field.clearText() },
                    )
                }
            }
        },
    )
}

@Composable
private fun rememberSyncedFieldState(
    query: String,
    onQueryChange: (String) -> Unit,
): TextFieldState {
    val field = rememberTextFieldState(query)
    val reported = remember { ArrayDeque<String>() }
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)

    LaunchedEffect(field) {
        snapshotFlow { field.text.toString() }
            .drop(1)
            .collect { text ->
                reported.addLast(text)
                latestOnQueryChange(text)
            }
    }

    // The field owns the text, so typing never waits for the caller. A query it reported comes back late and is
    // ignored; any other value was set by the caller and replaces the text.
    SideEffect(query) {
        val index = reported.indexOf(query)

        if (index >= 0) {
            repeat(index + 1) { reported.removeFirst() }
        } else if (field.text.toString() != query) {
            field.setTextAndPlaceCursorAtEnd(query)
        }
    }

    return field
}
