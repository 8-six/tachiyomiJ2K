package tachi.ktlint

import com.intellij.lang.ASTNode
import io.github.ktlint.core.rule.engine.core.api.ElementType
import io.github.ktlint.core.rule.engine.core.api.RuleId
import io.github.ktlint.core.rule.engine.core.api.RuleV2
import io.github.ktlint.core.rule.engine.core.api.RuleV2.About

/**
 * A corner comes from `MaterialTheme.shapes`, so it follows the reader's setting, and the cover of a row has one of the
 * two sizes of `TachiTokens`. It reports only. A corner under 5 dp is a detail of a drawing, and a cover from 100 dp up
 * stands in a grid, a carousel or a header. Another one with a size of its own says why beside
 * `@Suppress("ktlint:tachi:fixed-shape")`.
 */
class FixedShapeRule :
    RuleV2(
        ruleId = RuleId("$RULE_SET_ID:fixed-shape"),
        about = About(),
    ) {
    private var isExempt = false
    private var namedCorners = emptySet<String>()

    override fun beforeVisitChildNodes(node: ASTNode) {
        when (node.elementType) {
            ElementType.FILE -> namedCorners = node.namedCorners()
            ElementType.PACKAGE_DIRECTIVE -> isExempt = COMPONENT_PACKAGES.any(node.text::contains)
            ElementType.IMPORT_LIST -> isExempt = isExempt || EXEMPT_IMPORTS.any(node.text::contains)
            ElementType.PROPERTY -> if (!isExempt) checkCoverSize(node)
            ElementType.CALL_EXPRESSION -> if (!isExempt && !node.isInPreview()) checkCall(node)
        }
    }

    private fun checkCall(node: ASTNode) {
        when (node.callee()) {
            ROUNDED_CORNER -> checkCorners(node)
            COVER_IMAGE -> node.sizes().filter { size -> size.isRowCover() }.forEach(::reportCover)
        }
    }

    private fun checkCorners(node: ASTNode) {
        for (corner in node.arguments().filter { value -> value.isCorner() || value.text in namedCorners }) {
            emit(corner.startOffset, "Use 'MaterialTheme.shapes' in place of '${corner.text}'")
        }
    }

    private fun checkCoverSize(node: ASTNode) {
        val name = node.findChildByType(ElementType.IDENTIFIER)?.text.orEmpty()
        val size = node.lastChildNode

        if (COVER_SIZE.containsMatchIn(name) && size.isRowCover()) reportCover(size)
    }

    private fun reportCover(size: ASTNode) {
        emit(size.startOffset, "Use 'TachiTokens.SmallCover' or 'LargeCover' in place of '${size.text}'")
    }

    // The sizes given to the picture itself, at any depth of its modifier.
    private fun ASTNode.sizes(): List<ASTNode> =
        getChildren(null).flatMap { child ->
            if (child.elementType == ElementType.CALL_EXPRESSION && child.callee() in SIZE_CALLS) {
                child.arguments()
            } else {
                child.sizes()
            }
        }

    private fun ASTNode.arguments(): List<ASTNode> {
        val list = findChildByType(ElementType.VALUE_ARGUMENT_LIST) ?: return emptyList()

        return list.getChildren(null).mapNotNull { child ->
            if (child.elementType == ElementType.VALUE_ARGUMENT) child.lastChildNode else null
        }
    }

    private fun ASTNode.namedCorners(): Set<String> =
        getChildren(null)
            .filter { child -> child.elementType == ElementType.PROPERTY && child.lastChildNode.isCorner() }
            .mapNotNull { child -> child.findChildByType(ElementType.IDENTIFIER)?.text }
            .toSet()

    private fun ASTNode.isCorner(): Boolean = dpSize()?.let { size -> size >= SMALLEST_CORNER } == true

    private fun ASTNode.isRowCover(): Boolean = dpSize()?.let { size -> size < SMALLEST_GRID_COVER } == true

    private companion object {
        const val ROUNDED_CORNER = "RoundedCornerShape"
        const val COVER_IMAGE = "CoverImage"
        const val SMALLEST_CORNER = 5f
        const val SMALLEST_GRID_COVER = 100f

        val COVER_SIZE = Regex("Cover(?:Thumbnail)?(?:Size|Width|Height)$")
        val SIZE_CALLS = setOf("size", "width", "height")
        val COMPONENT_PACKAGES = listOf("eu.kanade.tachiyomi.core.ui", "eu.kanade.tachiyomi.core.designsystem")

        // A widget is drawn by the launcher, outside the app's theme.
        val EXEMPT_IMPORTS = listOf("import org.junit.", "import androidx.glance.")
    }
}
