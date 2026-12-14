package eu.kanade.tachiyomi

import eu.kanade.tachiyomi.source.model.SManga
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class AppInfoTest {
    @Test
    fun `configured values are exposed to extensions`() {
        var rating = SManga.ContentRating.Everyone

        AppInfo.configure(
            versionCode = 42,
            versionName = "1.2.3",
            maxContentRating = { rating },
        )

        assertEquals(42, AppInfo.getVersionCode())
        assertEquals("1.2.3", AppInfo.getVersionName())
        assertEquals(SManga.ContentRating.Everyone, AppInfo.getMaxContentRating())
        rating = SManga.ContentRating.Adults
        assertEquals(SManga.ContentRating.Adults, AppInfo.getMaxContentRating())
    }

    @Test
    fun `supported image MIME types include every J2K image type`() {
        assertEquals(
            listOf(
                "image/avif",
                "image/gif",
                "image/heif",
                "image/jpeg",
                "image/jxl",
                "image/png",
                "image/webp",
                "image/jp2",
            ),
            AppInfo.getSupportedImageMimeTypes(),
        )
    }
}
