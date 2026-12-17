package eu.kanade.tachiyomi.domain.library

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class SeriesTypeClassifierTest {
    @Test
    fun `series type classification follows J2K tag and source rules`() {
        assertEquals(SeriesType.MANGA, SeriesTypeClassifier.classify(tags = listOf("Action"), sourceName = "Source"))
        assertEquals(SeriesType.MANGA, SeriesTypeClassifier.classify(tags = listOf("Japanese"), sourceName = "Source"))
        assertEquals(SeriesType.COMIC, SeriesTypeClassifier.classify(tags = listOf("English"), sourceName = "Source"))
        assertEquals(SeriesType.COMIC, SeriesTypeClassifier.classify(tags = emptyList(), sourceName = "Tapas"))
        assertEquals(SeriesType.WEBTOON, SeriesTypeClassifier.classify(tags = listOf("Webtoon"), sourceName = "Source"))
        assertEquals(SeriesType.WEBTOON, SeriesTypeClassifier.classify(tags = emptyList(), sourceName = "Webtoon"))
        assertEquals(SeriesType.MANHUA, SeriesTypeClassifier.classify(tags = listOf("Chinese"), sourceName = "Source"))
        assertEquals(SeriesType.MANHUA, SeriesTypeClassifier.classify(tags = emptyList(), sourceName = "Manhua"))
        assertEquals(SeriesType.MANHWA, SeriesTypeClassifier.classify(tags = listOf("Manhwa"), sourceName = "Source"))
        assertEquals(SeriesType.MANHWA, SeriesTypeClassifier.classify(tags = emptyList(), sourceName = "Toonily"))
        assertEquals(
            SeriesType.MANHWA,
            SeriesTypeClassifier.classify(tags = listOf("Manhwa"), sourceName = "Webtoon"),
        )
        assertEquals(
            SeriesType.MANHUA,
            SeriesTypeClassifier.classify(tags = listOf("Manhua"), sourceName = "Webtoon"),
        )
        assertEquals(
            SeriesType.MANGA,
            SeriesTypeClassifier.classify(tags = listOf("Manga", "Manhwa"), sourceName = "Webtoon"),
        )
    }

    @Test
    fun `zh Hans and zh Hant tags classify as manhua regardless of case`() {
        val tags = listOf("zh-Hans", "zh-Hant", "zh-hans", "zh-hant", "ZH-HANS", "ZH-HANT")

        for (tag in tags) {
            assertEquals(
                SeriesType.MANHUA,
                SeriesTypeClassifier.classify(tags = listOf(tag), sourceName = "Source"),
                "tag $tag should classify as manhua",
            )
        }
    }

    @Test
    fun `series tags are found in any case and each type's own tag reads back as that type`() {
        assertEquals(true, SeriesTypeClassifier.isSeriesTag(" Long Strip "))
        assertEquals(true, SeriesTypeClassifier.isSeriesTag("Korean"))
        assertEquals(false, SeriesTypeClassifier.isSeriesTag("Action"))

        for (type in SeriesType.entries) {
            val tag = SeriesTypeClassifier.tagOf(type)

            assertEquals(true, SeriesTypeClassifier.isSeriesTag(tag))
            assertEquals(type, SeriesTypeClassifier.classify(tags = listOf(tag), sourceName = "Webtoon"))
        }
    }
}
