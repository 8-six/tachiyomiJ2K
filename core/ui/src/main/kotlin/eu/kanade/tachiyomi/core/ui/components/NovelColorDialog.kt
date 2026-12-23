package eu.kanade.tachiyomi.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import eu.kanade.tachiyomi.core.designsystem.theme.LocalTachiSpacing
import eu.kanade.tachiyomi.core.designsystem.theme.NovelPaper
import eu.kanade.tachiyomi.core.designsystem.theme.TachiTokens
import eu.kanade.tachiyomi.core.designsystem.theme.parseHexColor
import eu.kanade.tachiyomi.core.designsystem.theme.toHex
import eu.kanade.tachiyomi.core.ui.R

const val NOVEL_COLOR_FIELD_TAG = "novel_color_field"
const val NOVEL_COLOR_CONFIRM_TAG = "novel_color_confirm"
const val NOVEL_LOW_CONTRAST_TAG = "novel_low_contrast"

// "#RRGGBB".
private const val HEX_LENGTH = 7
private val SampleBorder = 1.dp

// A pasted code often has spaces around it.
private val HexInput =
    InputTransformation {
        val typed = asCharSequence().toString()
        val code = typed.trim().take(HEX_LENGTH)

        if (code != typed) replace(start = 0, end = length, text = code)
    }

/**
 * J2K's `NovelColorDialog`: picks one color of the novel reader's custom theme from [swatches] or as a hex code. A null
 * color is "chosen by contrast with the page", which only shows as a choice when [isAutomaticOffered]. [paper] is the
 * page a color would give, drawn as a sample; a hard to read one gets a warning and can still be picked.
 */
@Suppress("LongParameterList", "UnstableCollections") // Dialog slots; the swatches are fixed lists.
@Composable
fun NovelColorDialog(
    title: String,
    color: Color?,
    swatches: List<Color>,
    paper: (Color?) -> NovelPaper,
    onPick: (Color?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    isAutomaticOffered: Boolean = false,
) {
    val spacing = LocalTachiSpacing.current
    val field = rememberTextFieldState(color?.toHex().orEmpty())
    val hex = field.text.toString()
    val picked = parseHexColor(hex)
    val isAutomatic = isAutomaticOffered && hex.isBlank()

    TachiAlertDialog(
        onDismissRequest = onDismiss,
        modifier = modifier,
        title = { Text(text = title) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(spacing.medium),
            ) {
                PaperSample(paper = paper(picked ?: color.takeUnless { isAutomatic }))

                FlowRow(
                    modifier = Modifier.selectableGroup(),
                    horizontalArrangement = Arrangement.spacedBy(spacing.small),
                    verticalArrangement = Arrangement.spacedBy(spacing.small),
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (isAutomaticOffered) {
                        TachiFilterChip(
                            label = stringResource(R.string.ui_color_automatic),
                            selected = isAutomatic,
                            onClick = { field.clearText() },
                        )
                    }

                    swatches.forEach { swatch ->
                        TachiColorSwatch(
                            color = swatch,
                            label = swatch.toHex(),
                            isSelected = swatch == picked,
                            onClick = { field.setTextAndPlaceCursorAtEnd(swatch.toHex()) },
                        )
                    }
                }

                HexField(field = field, isError = picked == null && hex.isNotBlank())
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onPick(picked) },
                enabled = picked != null || isAutomatic,
                modifier = Modifier.heightIn(min = TachiTokens.TouchTarget).testTag(NOVEL_COLOR_CONFIRM_TAG),
            ) {
                Text(text = stringResource(android.R.string.ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.heightIn(min = TachiTokens.TouchTarget)) {
                Text(text = stringResource(android.R.string.cancel))
            }
        },
    )
}

@Composable
private fun HexField(
    field: TextFieldState,
    isError: Boolean,
) {
    OutlinedTextField(
        state = field,
        modifier = Modifier.fillMaxWidth().testTag(NOVEL_COLOR_FIELD_TAG),
        label = { Text(text = stringResource(R.string.ui_color_hex)) },
        supportingText =
            if (isError) {
                { Text(text = stringResource(R.string.ui_color_invalid)) }
            } else {
                null
            },
        isError = isError,
        inputTransformation = HexInput,
        lineLimits = TextFieldLineLimits.SingleLine,
        keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
    )
}

@Composable
private fun PaperSample(paper: NovelPaper) {
    val shape = MaterialTheme.shapes.small

    Column(verticalArrangement = Arrangement.spacedBy(LocalTachiSpacing.current.small)) {
        Text(
            text = stringResource(R.string.ui_color_sample),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(paper.background)
                    .border(SampleBorder, MaterialTheme.colorScheme.outlineVariant, shape)
                    .padding(LocalTachiSpacing.current.medium),
            style = MaterialTheme.typography.bodyLarge,
            color = paper.text,
        )

        if (!paper.isReadable) NovelLowContrastText()
    }
}

/** The warning under a color pair that is hard to read; nothing stops the user from keeping it. */
@Composable
fun NovelLowContrastText(modifier: Modifier = Modifier) {
    Text(
        text = stringResource(R.string.ui_low_contrast),
        modifier = modifier.testTag(NOVEL_LOW_CONTRAST_TAG).semantics { liveRegion = LiveRegionMode.Polite },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.error,
    )
}
