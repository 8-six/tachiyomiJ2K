package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/** Kotlin coding conventions, "Class layout". It reports only: moving members can change behavior. */
class ClassMemberOrderRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:class-member-order"),
        about = About(),
    ) {
    override fun beforeVisitChildNodes(node: ASTNode) {
        if (node.elementType != ElementType.CLASS_BODY) {
            return
        }

        var highest = Group.Properties

        for (member in node.getChildren(null)) {
            val group = member.group() ?: continue

            if (group < highest) {
                emit(member.startOffset, "${group.title} must come before ${highest.title}")
            } else {
                highest = group
            }
        }
    }

    private fun ASTNode.group(): Group? =
        when {
            elementType == ElementType.PROPERTY || elementType == ElementType.CLASS_INITIALIZER -> Group.Properties
            elementType == ElementType.SECONDARY_CONSTRUCTOR -> Group.Constructors
            elementType == ElementType.FUN -> Group.Functions
            isCompanionObject() -> Group.Companion
            else -> null
        }

    private fun ASTNode.isCompanionObject(): Boolean =
        elementType == ElementType.OBJECT_DECLARATION &&
            findChildByType(ElementType.MODIFIER_LIST)?.findChildByType(ElementType.COMPANION_KEYWORD) != null

    private enum class Group(
        val title: String,
    ) {
        Properties("properties and init blocks"),
        Constructors("secondary constructors"),
        Functions("functions"),
        Companion("the companion object"),
    }
}
