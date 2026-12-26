package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/**
 * A margin or a gap goes through `scaled`, so it follows the density the reader picked. It reports only. Under 5 dp it
 * is a detail of a drawing, and over 32 dp the room of something with a fixed size. Another gap that is part of a
 * drawing says so beside `@Suppress("ktlint:tachi:fixed-gap")`.
 */
class FixedGapRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:fixed-gap"),
        about = About(),
    ) {
    private var isExempt = false
    private var namedGaps = emptySet<String>()

    override fun beforeVisitChildNodes(node: ASTNode) {
        when (node.elementType) {
            ElementType.FILE -> namedGaps = node.namedGaps()
            ElementType.IMPORT_LIST -> isExempt = EXEMPT_IMPORTS.any(node.text::contains)
            ElementType.CALL_EXPRESSION -> if (!isExempt && node.callee() in GAP_CALLS) checkCall(node)
        }
    }

    private fun checkCall(node: ASTNode) {
        val arguments = node.findChildByType(ElementType.VALUE_ARGUMENT_LIST) ?: return

        if (node.isInPreview()) return

        for (gap in arguments.fixedGaps()) {
            emit(gap.startOffset, "Use 'scaled(${gap.text})', so the gap follows the app's density")
        }
    }

    private fun ASTNode.fixedGaps(): List<ASTNode> =
        when {
            elementType == ElementType.LAMBDA_EXPRESSION || isCheckedApart() -> emptyList()
            isFixedGap() -> listOf(this)
            elementType == ElementType.DOT_QUALIFIED_EXPRESSION -> lastChildNode.fixedGaps()
            else -> getChildren(null).flatMap { child -> child.fixedGaps() }
        }

    private fun ASTNode.isCheckedApart(): Boolean =
        elementType == ElementType.CALL_EXPRESSION && (callee() == SCALED || callee() in GAP_CALLS)

    private fun ASTNode.isFixedGap(): Boolean =
        when (elementType) {
            ElementType.DOT_QUALIFIED_EXPRESSION -> isGapSize()
            ElementType.REFERENCE_EXPRESSION -> text in namedGaps
            else -> false
        }

    private fun ASTNode.isGapSize(): Boolean {
        val size = DP.matchEntire(text) ?: return false

        return size.groupValues.last().toFloat() in SMALLEST_GAP..LARGEST_GAP
    }

    private fun ASTNode.namedGaps(): Set<String> =
        getChildren(null)
            .filter { child -> child.elementType == ElementType.PROPERTY && child.lastChildNode.isGapSize() }
            .mapNotNull { child -> child.findChildByType(ElementType.IDENTIFIER)?.text }
            .toSet()

    private fun ASTNode.callee(): String? = findChildByType(ElementType.REFERENCE_EXPRESSION)?.text

    private fun ASTNode.isInPreview(): Boolean =
        generateSequence(treeParent) { parent -> parent.treeParent }.any { parent ->
            parent.elementType == ElementType.FUN &&
                PREVIEW in parent.findChildByType(ElementType.MODIFIER_LIST)?.text.orEmpty()
        }

    private companion object {
        const val SCALED = "scaled"
        const val PREVIEW = "@Preview"
        const val SMALLEST_GAP = 5f
        const val LARGEST_GAP = 32f

        val DP = Regex("""(\d+(?:\.\d+)?)\.dp""")
        val GAP_CALLS = setOf("padding", "spacedBy", "PaddingValues")

        // A widget is drawn by the launcher, outside the app's theme.
        val EXEMPT_IMPORTS = listOf("import org.junit.", "import androidx.glance.")
    }
}
