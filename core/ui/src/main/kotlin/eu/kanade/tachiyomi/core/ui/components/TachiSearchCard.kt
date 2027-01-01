package eu.kanade.tachiyomi.core.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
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
 *
 * With [hasBackArrow], as on the main tabs, the icon becomes an arrow that leaves the search. A page with its own way
 * back at the top keeps the icon. A [selectionRow] takes the search's place while the page has a selection.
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
    hasBackArrow: Boolean = false,
    selectionRow: (@Composable () -> Unit)? = null,
    typedActions: @Composable RowScope.() -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
) {
    val focusManager = LocalFocusManager.current
    val focusRequester = remember { FocusRequester() }
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val isOpen = hasBackArrow && isFocused
    val isActive = isOpen || field.text.isNotEmpty()
    val leave = {
        field.clearText()

        if (hasBackArrow) focusManager.clearFocus()
    }

    BackHandler(enabled = isActive && selectionRow == null, onBack = leave)

    TachiSearchCard(modifier = modifier) {
        TachiSelectionSwap(selectionRow = selectionRow) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (hasBackArrow) {
                    SearchLeadingIcon(isActive = isActive, onClose = leave, onOpen = focusRequester::requestFocus)
                } else {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier =
                            Modifier
                                .padding(horizontal = LocalTachiSpacing.current.medium)
                                .size(TachiTokens.Icon),
                    )
                }

                TachiBarSearchInput(
                    state = field,
                    onSearch = onSearch,
                    hint = { SearchHint(hint) },
                    modifier = fieldModifier.weight(1f).focusRequester(focusRequester),
                    interactionSource = interactionSource,
                )

                if (field.text.isNotEmpty()) {
                    TachiIconButton(
                        icon = Icons.Default.Close,
                        contentDescription = clearLabel,
                        onClick = field::clearText,
                    )
                    typedActions()
                }

                IncognitoMark()
                actions()
            }
        }
    }
}

@Composable
private fun SearchHint(hint: String) {
    Text(
        text = hint,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}
