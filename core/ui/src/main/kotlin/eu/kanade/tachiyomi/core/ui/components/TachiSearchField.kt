package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.ui.R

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
    val clearDescription = clearContentDescription ?: stringResource(R.string.ui_clear_search)

    OutlinedTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier.fillMaxWidth().heightIn(min = TachiTokens.TouchTarget),
        enabled = enabled,
        placeholder = { Text(text = placeholder) },
        leadingIcon = {
            Icon(
                imageVector = Icons.Default.Search,
                contentDescription = null,
                modifier = Modifier.size(TachiTokens.Icon),
            )
        },
        trailingIcon =
            if (query.isNotEmpty()) {
                {
                    IconButton(
                        onClick = { onQueryChange("") },
                        modifier = Modifier.size(TachiTokens.TouchTarget),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Clear,
                            contentDescription = clearDescription,
                            modifier = Modifier.size(TachiTokens.Icon),
                        )
                    }
                }
            } else {
                null
            },
        singleLine = true,
    )
}
