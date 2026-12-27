package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType

private const val PREVIEW = "@Preview"
private val DP = Regex("""(\d+(?:\.\d+)?)\.dp""")

/** The number of a size written out, as `16.dp`. */
internal fun ASTNode.dpSize(): Float? {
    val size = DP.matchEntire(text) ?: return null

    return size.groupValues.last().toFloat()
}

/** The name of the function a call expression calls. */
internal fun ASTNode.callee(): String? = findChildByType(ElementType.REFERENCE_EXPRESSION)?.text

internal fun ASTNode.isInPreview(): Boolean =
    generateSequence(treeParent) { parent -> parent.treeParent }.any { parent ->
        parent.elementType == ElementType.FUN &&
            PREVIEW in parent.findChildByType(ElementType.MODIFIER_LIST)?.text.orEmpty()
    }
