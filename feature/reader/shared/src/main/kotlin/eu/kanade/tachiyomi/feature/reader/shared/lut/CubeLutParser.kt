package eu.kanade.tachiyomi.feature.reader.shared.lut

/** Reads the text of an Adobe or Resolve `.cube` file. Only 3D tables are accepted, as the page shader needs. */
object CubeLutParser {
    private const val CHANNELS = CubeLut.CHANNELS
    private val WHITESPACE = Regex("\\s+")

    fun parse(text: CharSequence): CubeLutResult {
        val reader = Reader()
        val lines = text.lineSequence().iterator()

        while (reader.problem == null && lines.hasNext()) reader.read(lines.next())

        return reader.result()
    }

    private class Reader {
        var problem: CubeLutProblem? = null
            private set
        private var size = 0
        private var values = FloatArray(0)
        private var count = 0
        private val domainMin = floatArrayOf(0f, 0f, 0f)
        private val domainMax = floatArrayOf(1f, 1f, 1f)

        fun read(raw: String) {
            val line = raw.substringBefore('#').trim()

            if (line.isEmpty()) return

            val tokens = line.split(WHITESPACE)
            val first = tokens.first()

            if (first.first().isLetter() && first.toFloatOrNull() == null) {
                readKeyword(keyword = first.uppercase(), arguments = tokens.drop(1))
            } else {
                readEntry(tokens)
            }
        }

        fun result(): CubeLutResult {
            val total = size * size * size
            val found =
                problem
                    ?: CubeLutProblem.NOT_3D.takeIf { size == 0 }
                    ?: CubeLutProblem.WRONG_ENTRY_COUNT.takeIf { count != total }
                    ?: CubeLutProblem.BAD_HEADER.takeIf { (0 until CHANNELS).any { c -> domainMax[c] <= domainMin[c] } }

            return found?.let(CubeLutResult::Invalid) ?: CubeLutResult.Parsed(CubeLut(size = size, values = scaled()))
        }

        private fun readKeyword(
            keyword: String,
            arguments: List<String>,
        ) {
            when (keyword) {
                "TITLE", "LUT_1D_INPUT_RANGE" -> Unit

                "LUT_1D_SIZE" -> problem = CubeLutProblem.NOT_3D

                "LUT_3D_SIZE" -> readSize(arguments)

                "DOMAIN_MIN" -> readDomain(arguments, domainMin)

                "DOMAIN_MAX" -> readDomain(arguments, domainMax)

                "LUT_3D_INPUT_RANGE" -> readInputRange(arguments)

                // Vendor keywords may come before the table; inside it, a word is a broken entry.
                else -> if (count > 0) problem = CubeLutProblem.BAD_ENTRY
            }
        }

        private fun readSize(arguments: List<String>) {
            val parsed = arguments.singleOrNull()?.toIntOrNull()

            problem =
                when {
                    size != 0 || count > 0 -> CubeLutProblem.BAD_HEADER
                    parsed == null || parsed !in CubeLut.MIN_SIZE..CubeLut.MAX_SIZE -> CubeLutProblem.UNSUPPORTED_SIZE
                    else -> null
                }

            if (problem == null && parsed != null) {
                size = parsed
                values = FloatArray(parsed * parsed * parsed * CHANNELS)
            }
        }

        private fun readDomain(
            arguments: List<String>,
            target: FloatArray,
        ) {
            val numbers = arguments.finiteNumbers()

            if (numbers == null || numbers.size != CHANNELS) {
                problem = CubeLutProblem.BAD_HEADER
            } else {
                numbers.forEachIndexed { channel, value -> target[channel] = value }
            }
        }

        private fun readInputRange(arguments: List<String>) {
            val numbers = arguments.finiteNumbers()

            if (numbers == null || numbers.size != 2) {
                problem = CubeLutProblem.BAD_HEADER
            } else {
                domainMin.fill(numbers[0])
                domainMax.fill(numbers[1])
            }
        }

        private fun readEntry(tokens: List<String>) {
            val numbers = tokens.finiteNumbers()

            problem =
                when {
                    size == 0 -> CubeLutProblem.NOT_3D
                    numbers == null || numbers.size != CHANNELS -> CubeLutProblem.BAD_ENTRY
                    count == size * size * size -> CubeLutProblem.WRONG_ENTRY_COUNT
                    else -> null
                }

            if (problem == null && numbers != null) {
                numbers.copyInto(values, destinationOffset = count * CHANNELS)
                count++
            }
        }

        private fun scaled(): FloatArray =
            FloatArray(values.size) { index ->
                val channel = index % CHANNELS

                (values[index] - domainMin[channel]) / (domainMax[channel] - domainMin[channel])
            }

        private fun List<String>.finiteNumbers(): FloatArray? {
            val numbers = map { token -> token.toFloatOrNull()?.takeIf(Float::isFinite) }

            return if (numbers.any { number -> number == null }) null else FloatArray(size) { i -> numbers[i] ?: 0f }
        }
    }
}
