package eu.kanade.tachiyomi.source.local

import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.parser.Parser

internal object ComicInfoParser {
    /**
     * The XML parser of Jsoup reads no DTD and fetches no external entity, so a hostile file cannot read local files
     * or call the network. Input larger than [LocalLimits.METADATA_BYTES] is refused before parsing.
     */
    fun parse(bytes: ByteArray): ComicInfo? {
        if (bytes.size > LocalLimits.METADATA_BYTES) {
            return null
        }

        val root = Jsoup.parse(String(bytes, charsetOf(bytes)), "", Parser.xmlParser()).selectFirst("ComicInfo")

        return root?.let { element ->
            ComicInfo(
                title = element.textOf("Title"),
                number = element.textOf("Number")?.toFloatOrNull(),
                scanlator = element.textOf("Translator"),
            )
        }
    }

    private fun Element.textOf(tag: String): String? =
        selectFirst(tag)?.run { text().trim().takeIf { it.isNotEmpty() } }
}
