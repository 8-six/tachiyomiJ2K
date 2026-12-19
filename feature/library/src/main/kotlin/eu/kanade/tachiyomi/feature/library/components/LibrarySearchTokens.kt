package eu.kanade.tachiyomi.feature.library.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.feature.library.R

private val TokensEdge = 16.dp
private val TokenGap = 8.dp

/** What each chip types into the search: a field to look in, a NOT sign or an OR. */
internal val LibrarySearchTokens: List<String> =
    listOf("title:", "author:", "artist:", "tag:", "source:", "type:", "lang:", "-", "||")

/**
 * J2K's advanced search: while the search card has the focus, a chip types a field (`author:`, `tag:`, `source:`…) or
 * an operator (`-` for NOT, `||` for OR) into it, so the query syntax needs no memory.
 */
@Composable
internal fun LibrarySearchTokenChips(
    field: TextFieldState,
    isVisible: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(visible = isVisible, modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(start = TokensEdge, end = TokensEdge, bottom = TokenGap),
            verticalArrangement = Arrangement.spacedBy(TokenGap),
        ) {
            Text(
                text = stringResource(R.string.library_search_tokens),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            TokenChips(field = field)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TokenChips(field: TextFieldState) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(TokenGap)) {
        LibrarySearchTokens.forEach { token ->
            SuggestionChip(onClick = { field.typeToken(token) }, label = { Text(token) })
        }
    }
}

// A field or operator goes after a space, unless the query is empty or already ends in one.
internal fun TextFieldState.typeToken(token: String) {
    edit {
        if (length > 0 && !asCharSequence().endsWith(" ") && !endsWithNot()) append(' ')

        append(token)
        placeCursorAtEnd()
    }
}

// A `-` typed by the chip negates the next field, so no space may separate them.
private fun TextFieldState.endsWithNot(): Boolean {
    val text = text

    return text.endsWith("-") && (text.length == 1 || text[text.length - 2] == ' ')
}
