package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About
import io.github.ktlint.core.rule.engine.core.api.isPartOfComment
import io.github.ktlint.core.rule.engine.core.api.isWhiteSpace

/** Kotlin coding conventions, "Overload placement". It reports only. */
class OverloadsAdjacentRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:overloads-adjacent"),
        about = About(),
    ) {
    override fun beforeVisitChildNodes(node: ASTNode) {
        if (node.elementType != ElementType.CLASS_BODY && node.elementType != ElementType.FILE) {
            return
        }

        val seen = mutableSetOf<String>()
        var previousKey: String? = null

        for (member in node.getChildren(null).filterNot { it.isWhiteSpace || it.isPartOfComment }) {
            val key = member.functionKey()

            if (key != null && key != previousKey && !seen.add(key)) {
                emit(member.startOffset, "Overloads of '${member.functionName().orEmpty()}' must be next to each other")
            }

            previousKey = key
        }
    }

    private fun ASTNode.functionName(): String? = findChildByType(ElementType.IDENTIFIER)?.text

    private fun ASTNode.functionKey(): String? {
        if (elementType != ElementType.FUN) {
            return null
        }

        val receiver = findChildByType(ElementType.TYPE_REFERENCE)?.takeIf { findChildByType(ElementType.DOT) != null }

        return "${receiver?.text.orEmpty()}.${functionName().orEmpty()}"
    }
}
