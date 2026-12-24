package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/** A blank line before `if`, `when`, a loop, `try`, `return` and `throw`. */
class BlankLineBeforeStatementRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:blank-line-before-statement"),
        about = About(),
    ) {
    private val guardedStatements =
        setOf(
            ElementType.IF,
            ElementType.WHEN,
            ElementType.FOR,
            ElementType.WHILE,
            ElementType.DO_WHILE,
            ElementType.TRY,
            ElementType.RETURN,
            ElementType.THROW,
        )

    override fun beforeVisitChildNodes(node: ASTNode) {
        val edge = missingBlankLineAbove(node) ?: return

        emit(edge.startOffset, "Expected a blank line before this statement") {
            edge.treePrev.insertBlankLine()
        }
    }

    private fun missingBlankLineAbove(node: ASTNode): ASTNode? {
        val previous = node.previousCodeSibling()

        val isExempt =
            node.elementType !in guardedStatements ||
                !node.isBlockStatement() ||
                previous == null ||
                previous.elementType == ElementType.LBRACE ||
                isOneLineGuardSequence(node, previous)

        val edge = node.leadingEdge()
        val gap = edge.treePrev

        return edge.takeIf { !isExempt && gap.isNewlineWithoutBlankLine() }
    }

    private fun isOneLineGuardSequence(
        node: ASTNode,
        previous: ASTNode,
    ): Boolean = !node.textContains('\n') && !previous.textContains('\n') && previous.elementType in guardedStatements
}
