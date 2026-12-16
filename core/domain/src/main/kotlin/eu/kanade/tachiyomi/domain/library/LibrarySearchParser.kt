package eu.kanade.tachiyomi.domain.library

internal class LibrarySearchParser {
    fun parse(query: String): LibrarySearch {
        val tokens = LibrarySearchLexer().tokenize(query)
        val root = Parser(tokens).parse()
        val terms = mutableListOf<LibrarySearchTerm>()

        collectTerms(node = root, isNegated = false, terms = terms)

        return LibrarySearch(terms = terms, expression = root)
    }

    private fun collectTerms(
        node: LibrarySearchNode,
        isNegated: Boolean,
        terms: MutableList<LibrarySearchTerm>,
    ) {
        when (node) {
            is LibrarySearchNode.And -> {
                node.children.forEach { child -> collectTerms(child, isNegated, terms) }
            }

            is LibrarySearchNode.Or -> {
                node.children.forEach { child -> collectTerms(child, isNegated, terms) }
            }

            is LibrarySearchNode.Not -> {
                collectTerms(node.child, !isNegated, terms)
            }

            is LibrarySearchNode.General -> {
                terms += LibrarySearchTerm(field = null, value = node.value, isNegated = isNegated)
            }

            is LibrarySearchNode.Field -> {
                terms += LibrarySearchTerm(field = node.field, value = node.value, isNegated = isNegated)
            }

            is LibrarySearchNode.Comparison,
            LibrarySearchNode.Empty,
            -> {
            }
        }
    }

    private class Parser(
        private val tokens: List<LibrarySearchToken>,
    ) {
        private var index = 0

        fun parse(): LibrarySearchNode {
            if (tokens.isEmpty()) return LibrarySearchNode.And(emptyList())

            return parseOr()
        }

        private fun peek(): LibrarySearchToken? = tokens.getOrNull(index)

        private fun advance(): LibrarySearchToken? = tokens.getOrNull(index++)

        private fun parseOr(): LibrarySearchNode {
            val nodes = mutableListOf<LibrarySearchNode>()

            nodes += parseAnd()

            while (peek() is LibrarySearchToken.Or) {
                advance()
                nodes += parseAnd()
            }

            return if (nodes.size == 1) nodes.first() else LibrarySearchNode.Or(nodes)
        }

        private fun parseAnd(): LibrarySearchNode {
            val nodes = mutableListOf<LibrarySearchNode>()

            while (index < tokens.size && peek() !is LibrarySearchToken.Or && peek() !is LibrarySearchToken.RParen) {
                if (peek() is LibrarySearchToken.And) {
                    advance()
                }

                nodes += parseTerm()
            }

            val filtered = nodes.filter { node -> node !is LibrarySearchNode.Empty }

            return when {
                filtered.isEmpty() -> LibrarySearchNode.Empty
                filtered.size == 1 -> filtered.first()
                else -> LibrarySearchNode.And(filtered)
            }
        }

        private fun parseTerm(): LibrarySearchNode {
            val isNegated = parseNegation()
            val node =
                if (peek() is LibrarySearchToken.LParen) {
                    parseGroup()
                } else {
                    parseToken(advance())
                }

            return when {
                node is LibrarySearchNode.Empty -> LibrarySearchNode.Empty
                isNegated -> LibrarySearchNode.Not(node)
                else -> node
            }
        }

        private fun parseNegation(): Boolean {
            var isNegated = false

            while (peek() is LibrarySearchToken.Not) {
                advance()
                isNegated = !isNegated
            }

            return isNegated
        }

        private fun parseGroup(): LibrarySearchNode {
            advance()
            val subTree = parseOr()

            if (peek() is LibrarySearchToken.RParen) {
                advance()
            }

            return subTree
        }

        private fun parseToken(token: LibrarySearchToken?): LibrarySearchNode =
            when (token) {
                is LibrarySearchToken.General -> LibrarySearchNode.General(token.value)

                is LibrarySearchToken.Field -> parseField(token)

                is LibrarySearchToken.CompField -> parseComparison(token)

                LibrarySearchToken.LParen,
                LibrarySearchToken.RParen,
                LibrarySearchToken.And,
                LibrarySearchToken.Or,
                LibrarySearchToken.Not,
                null,
                -> LibrarySearchNode.Empty
            }

        private fun parseField(token: LibrarySearchToken.Field): LibrarySearchNode {
            val field = LibrarySearchField.fromAlias(token.field)

            return if (field == null) {
                LibrarySearchNode.General("${token.field}:${token.value}")
            } else {
                LibrarySearchNode.Field(field = field, value = token.value)
            }
        }

        private fun parseComparison(token: LibrarySearchToken.CompField): LibrarySearchNode {
            val field = LibrarySearchComparisonField.fromAlias(token.field)
            val comparator = LibrarySearchComparator.fromSymbol(token.comparator)

            return if (field == null || comparator == null) {
                LibrarySearchNode.General("${token.field}${token.comparator}${token.value}")
            } else {
                LibrarySearchNode.Comparison(field = field, comparator = comparator, value = token.value)
            }
        }
    }
}
