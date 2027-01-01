package eu.kanade.tachiyomi.core.track.mangabaka

import eu.kanade.tachiyomi.core.track.TrackJson
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_DEFAULT
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_FIRST
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_LATEST
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.COVER_TYPE_ANY
import eu.kanade.tachiyomi.core.track.mangabaka.MangaBakaMetadataOptions.Companion.LANGUAGE_ANY
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/**
 * J2K's `MangaBakaCoversTest`, on the real covers of https://mangabaka.org/manhwa/5307: 25 covers in 6 languages,
 * volumes, seasons and others, up to number 8, and several of the same number.
 */
class MangaBakaCoversTest {
    private val images by lazy {
        TrackJson.decodeFromString<MangaBakaImagesPage>(MangaBakaTestSupport.fixture("images_5307.json")).data
    }

    private fun urlOf(id: Long): String? = images.first { it.id == id }.url

    @Suppress("LongParameterList") // Every filter of the choice, each with the default of the tests.
    private fun choose(
        mode: String,
        language: String = LANGUAGE_ANY,
        type: String = COVER_TYPE_ANY,
        isSafeOnly: Boolean = true,
        original: String? = "ko",
        list: List<MangaBakaImage> = images,
    ): String? {
        val chosen =
            MangaBakaCovers.choose(
                images = list,
                language = language,
                options = MangaBakaMetadataOptions(coverMode = mode, coverType = type, isCoverSafeOnly = isSafeOnly),
                originalLanguage = original,
            )

        return chosen?.url
    }

    @Suppress("LongParameterList") // One parameter per field of an image that the choice looks at.
    private fun image(
        id: Long,
        index: Double?,
        language: String,
        createdAt: String,
        rating: String = "safe",
        width: Int? = null,
        height: Int? = null,
    ): MangaBakaImage =
        MangaBakaImage(
            id = id,
            type = "season",
            language = language,
            indexNumeric = index,
            contentRating = rating,
            createdAt = createdAt,
            image =
                MangaBakaImage.ImageFile(
                    raw = MangaBakaItem.RawCover(url = "https://img/$id", width = width, height = height),
                ),
        )

    @Test
    fun `the real series has many covers`() {
        assertEquals(25, images.size)
    }

    @Test
    fun `latest is the highest numbered cover`() {
        // Number 8, the only one of its number.
        assertEquals(urlOf(id = 125_164), choose(COVER_LATEST))
    }

    @Test
    fun `first is the lowest numbered cover`() {
        // Volume 0 from LINE Manga.
        assertEquals(urlOf(id = 125_181), choose(COVER_FIRST))
    }

    @Test
    fun `latest respects the language`() {
        assertEquals(urlOf(id = 125_165), choose(COVER_LATEST, language = "en"))
        assertEquals(urlOf(id = 125_183), choose(COVER_LATEST, language = "ja"))
        // zh also covers zh-Hant.
        assertEquals(urlOf(id = 125_168), choose(COVER_LATEST, language = "zh"))
    }

    @Test
    fun `latest respects the type`() {
        assertEquals(urlOf(id = 125_181), choose(COVER_LATEST, type = "volume"))
        assertEquals(urlOf(id = 125_172), choose(COVER_LATEST, type = "other"))
        assertEquals(urlOf(id = 125_164), choose(COVER_LATEST, type = "season"))
    }

    @Test
    fun `any type is any that shows the front`() {
        val fronts = images.filter { it.type != "other" }.map { it.url }

        assertEquals(24, fronts.size)
        assertNull(choose(COVER_LATEST, list = images.filter { it.type == "other" }))
    }

    @Test
    fun `no cover left after filtering gives nothing`() {
        assertNull(choose(COVER_LATEST, language = "de"))
        assertNull(choose(COVER_LATEST, list = emptyList()))
    }

    @Test
    fun `the default mode never picks an extra cover`() {
        assertNull(choose(COVER_DEFAULT))
    }

    @Test
    fun `of the same number the original language wins, then the newest upload`() {
        val list =
            listOf(
                image(id = 1, index = 3.0, language = "en", createdAt = "2026-06-01"),
                image(id = 2, index = 3.0, language = "ko", createdAt = "2026-01-01"),
                image(id = 3, index = 3.0, language = "ko", createdAt = "2026-05-01"),
            )

        assertEquals("https://img/3", choose(COVER_LATEST, original = "ko", list = list))
        // Without an original language only the upload date is left.
        assertEquals("https://img/1", choose(COVER_LATEST, original = null, list = list))
    }

    @Test
    fun `of the same number and language the bigger cover wins, as the same cover is on several sites`() {
        // Like numbers 7 of the real series: 480 and 690 wide, the smaller one uploaded later.
        val list =
            listOf(
                image(id = 1, index = 7.0, language = "ko", createdAt = "2026-06-28", width = 480, height = 700),
                image(id = 2, index = 7.0, language = "ko", createdAt = "2026-03-10", width = 690, height = 1000),
            )

        assertEquals("https://img/2", choose(COVER_LATEST, list = list))
        // The first cover prefers the bigger one as well.
        assertEquals("https://img/2", choose(COVER_FIRST, list = list))
    }

    @Test
    fun `a cover too small to be sharp loses to an older sharp one`() {
        val list =
            listOf(
                image(id = 1, index = 1.0, language = "ko", createdAt = "2026-01-01", width = 300, height = 430),
                image(id = 2, index = 5.0, language = "ko", createdAt = "2026-02-01", width = 690, height = 1000),
                image(id = 3, index = 6.0, language = "ko", createdAt = "2026-03-01", width = 800, height = 1150),
                image(id = 4, index = 7.0, language = "ko", createdAt = "2026-04-01", width = 300, height = 430),
            )

        assertEquals("https://img/3", choose(COVER_LATEST, list = list))
        assertEquals("https://img/2", choose(COVER_FIRST, list = list))
        // When every one is small the newest is still the newest.
        assertEquals("https://img/4", choose(COVER_LATEST, list = listOf(list.first(), list.last())))
    }

    @Test
    fun `a cover of unknown size is not held back`() {
        val list =
            listOf(
                image(id = 1, index = 5.0, language = "ko", createdAt = "2026-01-01", width = 690, height = 1000),
                image(id = 2, index = 6.0, language = "ko", createdAt = "2026-02-01"),
            )

        assertEquals("https://img/2", choose(COVER_LATEST, list = list))
    }

    @Test
    fun `the size of the chosen cover is known`() {
        val chosen =
            MangaBakaCovers.choose(
                images =
                    listOf(
                        image(
                            id = 1,
                            index = 1.0,
                            language = "ko",
                            createdAt = "2026-01-01",
                            width = 690,
                            height = 1000,
                        ),
                    ),
                language = LANGUAGE_ANY,
                options = MangaBakaMetadataOptions(),
                originalLanguage = "ko",
            )

        val raw = checkNotNull(chosen).raw

        assertEquals(690, raw?.width)
        assertEquals(1000, raw?.height)
    }

    @Test
    fun `unsafe covers are skipped unless allowed`() {
        val list =
            listOf(
                image(id = 1, index = 1.0, language = "ko", createdAt = "2026-01-01"),
                image(id = 2, index = 2.0, language = "ko", createdAt = "2026-01-01", rating = "erotica"),
            )

        assertEquals("https://img/1", choose(COVER_LATEST, list = list))
        assertEquals("https://img/2", choose(COVER_LATEST, isSafeOnly = false, list = list))
    }

    @Test
    fun `covers without a number lose against numbered ones`() {
        val list =
            listOf(
                image(id = 1, index = null, language = "ko", createdAt = "2026-09-01"),
                image(id = 2, index = 1.0, language = "ko", createdAt = "2026-01-01"),
            )

        assertEquals("https://img/2", choose(COVER_LATEST, list = list))
    }

    @Test
    fun `every group of the real tags is offered in the settings`() {
        val item =
            TrackJson
                .decodeFromString<MangaBakaResponse<MangaBakaItem>>(MangaBakaTestSupport.fixture("series_1_full.json"))
                .data
        val tags = item.tagsV2.orEmpty()

        assertEquals(emptySet<String>(), tags.map { it.category }.toSet() - MangaBakaMetadataOptions.TAG_CATEGORIES)
        assertEquals("Themes", tags.first { it.namePath?.startsWith("Themes") == true }.category)
        assertEquals("ko", item.originalLanguage)
        assertEquals("safe", item.contentRating)
    }
}
