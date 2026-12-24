package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/** A blank line between declarations and the code after them. */
class BlankLineAfterDeclarationsRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:blank-line-after-declarations"),
        about = About(),
    ) {
    override fun beforeVisitChildNodes(node: ASTNode) {
        val edge = edgeAfterDeclarations(node) ?: return

        emit(
            edge.startOffset + edge.textLength,
            "Expected a blank line between declarations and the code after them",
        ) {
            edge.treeNext.insertBlankLine()
        }
    }

    private fun edgeAfterDeclarations(node: ASTNode): ASTNode? {
        val next = node.nextCodeSibling()

        val isExempt =
            !node.isBlockStatement() ||
                !node.isDeclaration() ||
                next == null ||
                next.elementType == ElementType.RBRACE ||
                next.isDeclaration()

        val edge = node.trailingEdge()
        val gap = edge.treeNext

        return edge.takeIf { !isExempt && gap.isNewlineWithoutBlankLine() }
    }

    private fun ASTNode.isDeclaration(): Boolean =
        elementType == ElementType.PROPERTY || elementType == ElementType.DESTRUCTURING_DECLARATION
}
