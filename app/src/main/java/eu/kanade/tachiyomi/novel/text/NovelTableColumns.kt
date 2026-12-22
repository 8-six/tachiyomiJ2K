package eu.kanade.tachiyomi.novel.text

// 8SIX -->

/**
 * Column widths for a table drawn by the novel reader.
 *
 * The layout follows the spirit of CSS automatic table layout: columns first ask for their
 * preferred width, then give up space proportionally, and only shrink below their minimum
 * width when the available space cannot hold the minima.
 */
object NovelTableColumns {
    /**
     * Returns the content width of every column.
     *
     * Each column owns [spacing] px of padding and border, so the budget for content is
     * `available - spacing * columns`, clamped to at least 1 px per column. [minimum] holds
     * the widest unbreakable word of each column and [preferred] the widest unwrapped cell;
     * a preferred width below its minimum is raised to the minimum.
     *
     * If the preferred widths fit, they are returned unchanged and any leftover space is
     * left undistributed, so the table stays narrower than the screen. Otherwise, when the
     * minima fit, the space above the minima is shared in proportion to
     * `preferred - minimum`. When even the minima do not fit, the minima are scaled down in
     * proportion to fit, with every column keeping at least 1 px. Proportional shares are
     * rounded so that they sum exactly to the budget: leftover pixels go to the largest
     * fractional parts, ties to the lower column index.
     *
     * @throws IllegalArgumentException when [minimum] and [preferred] differ in size.
     */
    fun widths(
        minimum: IntArray,
        preferred: IntArray,
        available: Int,
        spacing: Int,
    ): IntArray {
        require(minimum.size == preferred.size) { "minimum and preferred must have the same size" }
        if (minimum.isEmpty()) {
            return IntArray(0)
        }
        val columns = minimum.size
        val safeSpacing = spacing.coerceAtLeast(0)
        val effectiveMinimum = IntArray(columns) { index -> minimum[index].coerceAtLeast(0) }
        val effectivePreferred = IntArray(columns) { index -> maxOf(effectiveMinimum[index], preferred[index]) }
        val budget = maxOf(available.toLong() - safeSpacing.toLong() * columns, columns.toLong())
        val sumMinimum = effectiveMinimum.sumOf { it.toLong() }
        val sumPreferred = effectivePreferred.sumOf { it.toLong() }
        if (sumPreferred <= budget) {
            return effectivePreferred
        }
        if (sumMinimum <= budget) {
            val extra = (budget - sumMinimum).toInt()
            val weights = IntArray(columns) { index -> effectivePreferred[index] - effectiveMinimum[index] }
            val shares = distribute(weights, extra)
            return IntArray(columns) { index -> effectiveMinimum[index] + shares[index] }
        }
        return scaleDownToFit(effectiveMinimum, budget.toInt())
    }

    /**
     * Returns the x coordinate at which each column's content starts.
     *
     * Each column occupies [spacing] px plus its content width, and its content starts
     * `spacing / 2` px into that space, so column `i` starts at
     * `spacing / 2 + sum(widths[0 until i]) + spacing * i`.
     */
    fun cellStarts(
        widths: IntArray,
        spacing: Int,
    ): IntArray {
        val safeSpacing = spacing.coerceAtLeast(0)
        val starts = IntArray(widths.size)
        var x = safeSpacing / 2
        for (index in widths.indices) {
            starts[index] = x
            x += widths[index] + safeSpacing
        }
        return starts
    }

    private fun distribute(
        weights: IntArray,
        total: Int,
    ): IntArray {
        val result = IntArray(weights.size)
        if (weights.isEmpty() || total <= 0) {
            return result
        }
        val totalWeight = weights.sumOf { it.toLong() }
        if (totalWeight <= 0L) {
            val base = total / weights.size
            val remainder = total % weights.size
            for (index in result.indices) {
                result[index] = base + if (index < remainder) 1 else 0
            }
            return result
        }
        val remainders = LongArray(weights.size)
        var distributed = 0L
        for (index in weights.indices) {
            val numerator = total.toLong() * weights[index].toLong()
            val floor = numerator / totalWeight
            result[index] = floor.toInt()
            remainders[index] = numerator % totalWeight
            distributed += floor
        }
        var leftover = (total.toLong() - distributed).toInt()
        val order = weights.indices.sortedWith(compareByDescending<Int> { remainders[it] }.thenBy { it })
        var orderIndex = 0
        while (leftover > 0 && orderIndex < order.size) {
            result[order[orderIndex]]++
            leftover--
            orderIndex++
        }
        return result
    }

    private fun scaleDownToFit(
        minimum: IntArray,
        budget: Int,
    ): IntArray {
        val result = IntArray(minimum.size)
        val active = BooleanArray(minimum.size) { true }
        var remaining = budget
        while (true) {
            val activeIndices = minimum.indices.filter { active[it] }
            if (activeIndices.isEmpty()) {
                break
            }
            val activeTotal = activeIndices.sumOf { minimum[it].toLong() }
            val clamped = activeIndices.filter { index -> remaining.toLong() * minimum[index].toLong() < activeTotal }
            if (clamped.isEmpty()) {
                val weights = IntArray(activeIndices.size) { position -> minimum[activeIndices[position]] }
                val shares = distribute(weights, remaining)
                for ((position, index) in activeIndices.withIndex()) {
                    result[index] = shares[position]
                }
                break
            }
            for (index in clamped) {
                result[index] = 1
                active[index] = false
                remaining--
            }
            if (remaining <= 0) {
                break
            }
        }
        return result
    }
}
// 8SIX <--
