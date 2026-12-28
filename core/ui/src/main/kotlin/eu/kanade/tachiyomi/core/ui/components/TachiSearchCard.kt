package eu.kanade.tachiyomi.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.cover.fadesWithPage

// J2K's card frame: the 56 dp action bar, with 4 dp above and below the 48 dp card.
private val CardVertical = 4.dp

/** Where the floating search card of a main tab sits. */
@Composable
@ReadOnlyComposable
fun Modifier.tachiSearchCardPlace(): Modifier =
    fillMaxWidth().padding(horizontal = TachiTokens.ListHorizontalMargin, vertical = CardVertical)

/** The floating search card of the main tabs, its corners following the app's setting. */
@Composable
fun TachiSearchCard(
    modifier: Modifier = Modifier,
    elevation: Dp = 0.dp,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fadesWithPage().heightIn(min = TachiTokens.TouchTarget),
        shape = MaterialTheme.shapes.extraLarge,
        color = tachiSearchCardColor(),
        shadowElevation = elevation,
        content = content,
    )
}

/**
 * The search card as J2K's Recents and Browse show it: the search icon, the field with its [hint], a clear button
 * while there is text, and the incognito mark before the tab's [actions]. [typedActions] join the clear button. Back
 * clears the text before it leaves the page.
 */
@Suppress("LongParameterList") // The field, its texts and the card's slots.
@Composable
fun TachiSearchBar(
    field: TextFieldState,
    hint: String,
    clearLabel: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
    fieldModifier: Modifier = Modifier,
    typedActions: @Composable RowScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    BackHandler(enabled = field.text.isNotEmpty(), onBack = field::clearText)

    TachiSearchCard(modifier = modifier) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = LocalTachiSpacing.current.medium).size(TachiTokens.Icon),
            )
            SearchInput(field = field, hint = hint, onSearch = onSearch, modifier = fieldModifier.weight(1f))

            if (field.text.isNotEmpty()) {
                TachiIconButton(icon = Icons.Default.Close, contentDescription = clearLabel, onClick = field::clearText)
                typedActions()
            }

            IncognitoMark()
            actions()
        }
    }
}

@Composable
private fun SearchInput(
    field: TextFieldState,
    hint: String,
    onSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val style = MaterialTheme.typography.bodyLarge

    BasicTextField(
        state = field,
        lineLimits = TextFieldLineLimits.SingleLine,
        textStyle = style.copy(color = MaterialTheme.colorScheme.onSurface),
        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        onKeyboardAction = { onSearch() },
        modifier = modifier,
        decorator = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (field.text.isEmpty()) {
                    Text(
                        text = hint,
                        style = style,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                innerTextField()
            }
        },
    )
}
