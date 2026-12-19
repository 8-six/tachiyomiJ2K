package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/** docs/rules/readability.md, blank line rule 2. */
class BlankLineAfterBlockRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:blank-line-after-block"),
        about = About(),
    ) {
    override fun beforeVisitChildNodes(node: ASTNode) {
        val edge = blockEdgeWithoutBlankLine(node) ?: return

        emit(edge.startOffset + edge.textLength, "Expected a blank line after this block") {
            edge.treeNext.insertBlankLine()
        }
    }

    private fun blockEdgeWithoutBlankLine(node: ASTNode): ASTNode? {
        val next = node.nextCodeSibling()

        val isExempt =
            !node.isBlockStatement() ||
                !node.textContains('\n') ||
                node.lastLeaf().elementType != ElementType.RBRACE ||
                next == null ||
                next.elementType == ElementType.RBRACE

        val edge = node.trailingEdge()
        val gap = edge.treeNext

        return edge.takeIf { !isExempt && gap.isNewlineWithoutBlankLine() }
    }
}
