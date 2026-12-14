package tachi.ktlint

import com.intellij.lang.ASTNode
import com.intellij.psi.impl.source.tree.LeafElement
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.isPartOfComment
import io.github.ktlint.core.rule.engine.core.api.isWhiteSpace

private const val BLANK_LINE_NEWLINES = 2

internal fun ASTNode.isBlockStatement(): Boolean =
    treeParent?.elementType == ElementType.BLOCK &&
        !isWhiteSpace &&
        !isPartOfComment &&
        elementType != ElementType.LBRACE &&
        elementType != ElementType.RBRACE &&
        elementType != ElementType.SEMICOLON

internal fun ASTNode.newlineCount(): Int = text.count { it == '\n' }

internal fun ASTNode.hasBlankLine(): Boolean = isWhiteSpace && newlineCount() >= BLANK_LINE_NEWLINES

internal fun ASTNode?.isNewlineWithoutBlankLine(): Boolean = this != null && textContains('\n') && !hasBlankLine()

internal fun ASTNode.lastLeaf(): ASTNode {
    var leaf = this

    while (true) {
        leaf = leaf.lastChildNode ?: return leaf
    }
}

private fun ASTNode.isTrivia(): Boolean = isWhiteSpace || isPartOfComment

internal fun ASTNode.previousCodeSibling(): ASTNode? {
    var sibling = treePrev

    while (sibling != null && sibling.isTrivia()) {
        sibling = sibling.treePrev
    }

    return sibling
}

internal fun ASTNode.nextCodeSibling(): ASTNode? {
    var sibling = treeNext

    while (sibling != null && (sibling.isTrivia() || sibling.elementType == ElementType.SEMICOLON)) {
        sibling = sibling.treeNext
    }

    return sibling
}

/** The first node of the comment lines that sit directly above this node, or the node itself. */
internal fun ASTNode.leadingEdge(): ASTNode {
    var edge = this

    while (true) {
        val gap = edge.treePrev
        val comment = gap?.treePrev

        val isAttached =
            gap != null &&
                gap.isWhiteSpace &&
                gap.newlineCount() == 1 &&
                comment != null &&
                comment.isPartOfComment &&
                comment.treePrev?.let { it.isWhiteSpace && it.textContains('\n') } == true

        if (!isAttached) {
            return edge
        }

        edge = comment
    }
}

/** The node after which the next line starts: the statement, or its isTrailing comment on the same line. */
internal fun ASTNode.trailingEdge(): ASTNode {
    val gap = treeNext
    val comment = gap?.treeNext

    val isTrailing =
        gap != null &&
            gap.isWhiteSpace &&
            !gap.textContains('\n') &&
            comment != null &&
            comment.isPartOfComment

    return if (isTrailing) comment else this
}

/** Adds one newline to a whitespace node that has exactly one, so the gap becomes a blank line. */
internal fun ASTNode.insertBlankLine() {
    (this as LeafElement).rawReplaceWithText("\n$text")
}
