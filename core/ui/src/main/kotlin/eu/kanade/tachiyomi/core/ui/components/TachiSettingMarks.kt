package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import eu.kanade.tachiyomi.core.ui.R

/** The title of a [TachiSettingRow], with J2K's red asterisk when the setting differs from its default. */
@Composable
fun TachiSettingTitle(
    title: String,
    isModified: Boolean,
    modifier: Modifier = Modifier,
) {
    if (isModified) {
        val description = stringResource(R.string.ui_setting_modified_, title)
        val marker = MaterialTheme.colorScheme.error

        Text(
            text =
                buildAnnotatedString {
                    append(title)
                    withStyle(SpanStyle(color = marker)) { append("\u00A0*") }
                },
            modifier = modifier.semantics { contentDescription = description },
        )
    } else {
        Text(text = title, modifier = modifier)
    }
}

/** Puts a changed setting back to its default, which [defaultLabel] names when it has a name. */
@Composable
fun TachiRestoreButton(
    defaultLabel: String?,
    onRestore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description =
        if (defaultLabel.isNullOrBlank()) {
            stringResource(R.string.ui_restore_default)
        } else {
            stringResource(R.string.ui_restore_default_, defaultLabel)
        }

    TachiTooltip(label = description, modifier = modifier) {
        TachiIconButton(onClick = onRestore) {
            Icon(
                painter = painterResource(R.drawable.ic_restore_default_24dp),
                contentDescription = description,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
