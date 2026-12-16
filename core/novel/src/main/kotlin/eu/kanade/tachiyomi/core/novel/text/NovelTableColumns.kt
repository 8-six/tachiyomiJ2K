package eu.kanade.tachiyomi.core.novel.text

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
        val effectivePreferred = IntArray(columns) { index -> maxOf(a = effectiveMinimum[index], b = preferred[index]) }
        val budget = maxOf(a = available.toLong() - safeSpacing.toLong() * columns, b = columns.toLong())
        val sumMinimum = effectiveMinimum.sumOf { it.toLong() }
        val sumPreferred = effectivePreferred.sumOf { it.toLong() }

        return when {
            sumPreferred <= budget -> {
                effectivePreferred
            }

            sumMinimum <= budget -> {
                shareAboveMinimum(
                    minimum = effectiveMinimum,
                    preferred = effectivePreferred,
                    extra = (budget - sumMinimum).toInt(),
                )
            }

            else -> {
                scaleDownToFit(effectiveMinimum, budget.toInt())
            }
        }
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

    private fun shareAboveMinimum(
        minimum: IntArray,
        preferred: IntArray,
        extra: Int,
    ): IntArray {
        val weights = IntArray(minimum.size) { index -> preferred[index] - minimum[index] }
        val shares = distribute(weights, extra)

        return IntArray(minimum.size) { index -> minimum[index] + shares[index] }
    }

    private fun distribute(
        weights: IntArray,
        total: Int,
    ): IntArray {
        val totalWeight = weights.sumOf { it.toLong() }

        return when {
            weights.isEmpty() || total <= 0 -> IntArray(weights.size)
            totalWeight <= 0L -> distributeEvenly(weights.size, total)
            else -> distributeByWeight(weights, total, totalWeight)
        }
    }

    private fun distributeEvenly(
        size: Int,
        total: Int,
    ): IntArray {
        val base = total / size
        val remainder = total % size

        return IntArray(size) { index -> base + if (index < remainder) 1 else 0 }
    }

    private fun distributeByWeight(
        weights: IntArray,
        total: Int,
        totalWeight: Long,
    ): IntArray {
        val result = IntArray(weights.size)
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
        var activeIndices = minimum.indices.toList()
        var remaining = budget
        var isDone = false

        while (!isDone && activeIndices.isNotEmpty()) {
            val activeTotal = activeIndices.sumOf { minimum[it].toLong() }
            val clamped = activeIndices.filter { index -> remaining.toLong() * minimum[index].toLong() < activeTotal }

            if (clamped.isEmpty()) {
                val weights = IntArray(activeIndices.size) { position -> minimum[activeIndices[position]] }
                val shares = distribute(weights, remaining)

                for ((position, index) in activeIndices.withIndex()) {
                    result[index] = shares[position]
                }

                isDone = true
            } else {
                for (index in clamped) {
                    result[index] = 1
                    remaining--
                }

                activeIndices = activeIndices - clamped.toSet()
                isDone = remaining <= 0
            }
        }

        return result
    }
}
