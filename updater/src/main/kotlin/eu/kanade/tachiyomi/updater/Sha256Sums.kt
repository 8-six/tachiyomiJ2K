package eu.kanade.tachiyomi.updater

/** Reads a `sha256sum` listing, `<hex>  ./<file>` per line, into lower-case hashes by file name. */
object Sha256Sums {
    private val line = Regex("""^([0-9a-fA-F]{64})\s+\*?(?:\./)?(.+)$""")

    fun parse(text: String): Map<String, String> =
        text
            .lineSequence()
            .mapNotNull { row -> line.find(row.trim()) }
            .associate { match -> match.groupValues[2].trim() to match.groupValues[1].lowercase() }
}
