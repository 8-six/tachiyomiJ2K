package eu.kanade.tachiyomi.core.track.mangabaka

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** A series of MangaBaka, with the fields search results show. */
@Serializable
@Suppress("LongParameterList") // One parameter per field of MangaBaka's series JSON that search results use.
internal class MangaBakaItem(
    val id: Long,
    val cover: Cover,
    val description: String? = null,
    val published: Published,
    val status: String,
    val type: String,
    val rating: Double? = null,
    val titles: List<Title>? = null,
    val title: String? = null,
    @SerialName("native_title") val nativeTitle: String? = null,
    @SerialName("romanized_title") val romanizedTitle: String? = null,
) {
    /**
     * The title in the first of [order] that it has: a title language code, [TITLE_NATIVE] or
     * [TITLE_ROMANIZED]. Falls back to the main title when it has none of them. The default order is
     * the one of https://mangabaka.org/pages/announcements/15-titles-v2, as J2K's automatic choice.
     */
    fun chooseBestTitle(order: List<String> = TITLE_PRIORITIES): String {
        val found =
            order.distinct().firstNotNullOfOrNull { choice ->
                when (choice) {
                    TITLE_NATIVE -> nativeTitle?.takeIf { it.isNotBlank() }
                    TITLE_ROMANIZED -> romanizedTitle?.takeIf { it.isNotBlank() }
                    else -> bestTitleIn(choice)
                }
            }

        return found
            ?: title?.takeIf { it.isNotBlank() }
            ?: titles?.firstOrNull()?.title
            ?: "ID: $id - Could not find name! (report on the MangaBaka Discord)"
    }

    private fun bestTitleIn(language: String): String? =
        titles
            ?.filter { it.matchesLanguage(language) }
            ?.minByOrNull { it.rank(language) }
            ?.title

    @Serializable
    class Cover(
        val raw: RawCover? = null,
        val x150: ScaledCover? = null,
        val x250: ScaledCover? = null,
        val x350: ScaledCover? = null,
    ) {
        /** The largest cover available. */
        fun bestUrl(): String? = raw?.url ?: x350?.x1 ?: x250?.x1 ?: x150?.x1
    }

    @Serializable
    data class ScaledCover(
        val x1: String? = null,
    )

    @Serializable
    data class RawCover(
        val url: String? = null,
    )

    @Serializable
    data class Published(
        @SerialName("start_date") val startDate: String? = null,
    )

    @Serializable
    class Title(
        val language: String,
        val traits: List<String>,
        val title: String,
        @SerialName("is_primary") val isPrimary: Boolean,
    ) {
        /** Whether this title is in [code]: "zh" also covers "zh-Hant", but "ja" not the romanized "ja-Latn". */
        fun matchesLanguage(code: String): Boolean = language == code || isScriptOrRegionOf(code)

        private fun isScriptOrRegionOf(code: String): Boolean =
            !code.contains('-') && language.startsWith("$code-") && !language.endsWith("-Latn")

        /** How well this title stands for [code], lowest first, as J2K ranks them. */
        @Suppress("MagicNumber") // The ranks are only an order, J2K's 0 to 5.
        fun rank(code: String): Int =
            when {
                language == code && isPrimary -> 0
                language == code && "official" in traits -> 1
                language == code && "native" in traits -> 2
                language == code -> 3
                isPrimary -> 4
                else -> 5
            }
    }

    companion object {
        const val TITLE_NATIVE = "native"
        const val TITLE_ROMANIZED = "romanized"

        /** The languages a title is looked for in when the user didn't choose: English, then the original ones. */
        val TITLE_PRIORITIES = listOf("en", "ja-Latn", "ja", "ko-Latn", "ko", "zh-Latn", "zh")
    }
}
