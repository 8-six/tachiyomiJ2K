package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/**
 * Screens draw with the components of `core/ui`, which follow the app's settings, and not with Material's own. It
 * reports only. A component joins [REPLACEMENTS] once no screen uses the raw one any more. A file with a reason to
 * keep a raw one says so beside `@file:Suppress("ktlint:tachi:raw-component")`.
 */
class RawComponentRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:raw-component"),
        about = About(),
    ) {
    private var isExempt = false

    override fun beforeVisitChildNodes(node: ASTNode) {
        when (node.elementType) {
            ElementType.PACKAGE_DIRECTIVE -> isExempt = COMPONENT_PACKAGES.any(node.text::contains)
            ElementType.IMPORT_LIST -> isExempt = isExempt || TEST_IMPORT in node.text
            ElementType.IMPORT_DIRECTIVE -> if (!isExempt) checkImport(node)
        }
    }

    private fun checkImport(node: ASTNode) {
        val name =
            node.text
                .removePrefix("import ")
                .substringBefore(" as ")
                .trim()
        val replacement = REPLACEMENTS[name] ?: return

        emit(node.startOffset, "Use '$replacement' from core/ui in place of '${name.substringAfterLast('.')}'")
    }

    private companion object {
        const val MATERIAL = "androidx.compose.material3"
        const val TEST_IMPORT = "import org.junit."
        const val TAB_ROW = "TachiTabRow"

        val COMPONENT_PACKAGES = listOf("eu.kanade.tachiyomi.core.ui", "eu.kanade.tachiyomi.core.designsystem")

        val REPLACEMENTS =
            mapOf(
                // A search typed into a bar is one field; a file with another use for it says so.
                "androidx.compose.foundation.text.BasicTextField" to "TachiBarSearchInput",
                "$MATERIAL.AlertDialog" to "TachiAlertDialog",
                "$MATERIAL.AssistChip" to "TachiAssistChip",
                "$MATERIAL.BasicAlertDialog" to "TachiAlertDialog",
                "$MATERIAL.Button" to "TachiFilledButton",
                "$MATERIAL.Card" to "TachiCard",
                "$MATERIAL.CenterAlignedTopAppBar" to "TachiTopBar",
                "$MATERIAL.Checkbox" to "TachiCheckRow or TachiCheckbox",
                "$MATERIAL.CircularProgressIndicator" to "TachiProgressRing",
                "$MATERIAL.ContainedLoadingIndicator" to "TachiLoadingIndicator",
                "$MATERIAL.DatePickerDialog" to "TachiDatePickerDialog",
                "$MATERIAL.DropdownMenu" to "TachiDropdownMenu",
                "$MATERIAL.DropdownMenuItem" to "TachiMenuItem",
                "$MATERIAL.ElevatedCard" to "TachiCard",
                "$MATERIAL.ExtendedFloatingActionButton" to "TachiExtendedFab",
                "$MATERIAL.FilledTonalButton" to "TachiTonalButton",
                "$MATERIAL.FilledTonalIconButton" to "TachiTonalIconButton",
                "$MATERIAL.FilterChip" to "TachiFilterChip",
                "$MATERIAL.HorizontalDivider" to "TachiDivider",
                "$MATERIAL.IconButton" to "TachiIconButton",
                "$MATERIAL.IconToggleButton" to "TachiIconToggleButton",
                "$MATERIAL.InputChip" to "TachiInputChip",
                "$MATERIAL.LargeTopAppBar" to "TachiLargeScaffold",
                "$MATERIAL.LinearProgressIndicator" to "TachiLinearProgress",
                "$MATERIAL.ListItem" to "TachiListItem",
                "$MATERIAL.LoadingIndicator" to "TachiLoadingIndicator",
                "$MATERIAL.MediumTopAppBar" to "TachiLargeScaffold",
                "$MATERIAL.ModalBottomSheet" to "TachiModalBottomSheet",
                "$MATERIAL.OutlinedButton" to "TachiOutlinedButton",
                "$MATERIAL.OutlinedCard" to "TachiOutlinedCard",
                "$MATERIAL.OutlinedSecureTextField" to "TachiPasswordField",
                "$MATERIAL.OutlinedTextField" to "TachiTextField",
                "$MATERIAL.OutlinedToggleButton" to "TachiOutlinedToggleButton",
                "$MATERIAL.PrimaryTabRow" to TAB_ROW,
                "$MATERIAL.RadioButton" to "TachiRadioRow or TachiRadioButton",
                "$MATERIAL.RangeSlider" to "TachiSlider",
                "$MATERIAL.rememberSwipeToDismissBoxState" to "TachiSwipeRow",
                "$MATERIAL.Scaffold" to "TachiScaffold",
                "$MATERIAL.SecondaryTabRow" to TAB_ROW,
                "$MATERIAL.SegmentedButton" to "TachiSegmentedButtons",
                "$MATERIAL.SingleChoiceSegmentedButtonRow" to "TachiSegmentedButtons",
                "$MATERIAL.Slider" to "TachiSlider",
                "$MATERIAL.Snackbar" to "TachiSnackbarHost",
                "$MATERIAL.SnackbarHost" to "TachiSnackbarHost",
                "$MATERIAL.SuggestionChip" to "TachiSuggestionChip",
                "$MATERIAL.SwipeToDismissBox" to "TachiSwipeRow",
                "$MATERIAL.Switch" to "TachiSwitch",
                "$MATERIAL.Tab" to "TachiTab",
                "$MATERIAL.TabRow" to TAB_ROW,
                "$MATERIAL.TextButton" to "TachiTextButton",
                "$MATERIAL.TextField" to "TachiBarField",
                "$MATERIAL.ToggleButton" to "TachiToggleButton",
                "$MATERIAL.TooltipBox" to "TachiTooltip",
                "$MATERIAL.TopAppBar" to "TachiTopBar",
                "$MATERIAL.TriStateCheckbox" to "TachiTriStateCheckbox",
                "$MATERIAL.VerticalDivider" to "TachiVerticalDivider",
                "$MATERIAL.VerticalSlider" to "TachiVerticalSlider",
            )
    }
}
