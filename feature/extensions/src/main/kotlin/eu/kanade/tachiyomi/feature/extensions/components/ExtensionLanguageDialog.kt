package eu.kanade.tachiyomi.feature.extensions.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import eu.kanade.tachiyomi.core.ui.components.TachiAlertDialog
import eu.kanade.tachiyomi.core.ui.components.TachiCheckRow
import eu.kanade.tachiyomi.core.ui.components.TachiTextButton
import eu.kanade.tachiyomi.feature.extensions.R
import eu.kanade.tachiyomi.feature.extensions.state.ExtensionsUiState

const val EXTENSIONS_LANGUAGE_DIALOG_TAG = "extensions_language_dialog"
const val EXTENSIONS_LANGUAGE_DONE_TAG = "extensions_language_done"

/** J2K's extension language filter: a checkbox per language, stored in its `source_languages` preference. */
@Composable
internal fun ExtensionLanguageDialog(
    state: ExtensionsUiState,
    onToggle: (language: String, isEnabled: Boolean) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier.testTag(EXTENSIONS_LANGUAGE_DIALOG_TAG),
        title = { Text(text = stringResource(R.string.extensions_filter_languages)) },
        text = {
            if (state.availableLanguages.isEmpty()) {
                Text(
                    text = stringResource(R.string.extensions_no_languages),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    state.availableLanguages.forEach { language ->
                        LanguageCheckRow(
                            label = languageLabel(lang = language, locale = locale),
                            isChecked = language in state.enabledLanguages,
                            onChange = { isChecked -> onToggle(language, isChecked) },
                            modifier = Modifier.testTag("extensions_language_$language"),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TachiTextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag(EXTENSIONS_LANGUAGE_DONE_TAG),
            ) {
                Text(text = stringResource(R.string.extensions_done))
            }
        },
    )
}

@Composable
private fun LanguageCheckRow(
    label: String,
    isChecked: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    TachiCheckRow(isChecked = isChecked, onCheckedChange = onChange, modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
    }
}
