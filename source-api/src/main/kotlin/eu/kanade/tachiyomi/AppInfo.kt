package eu.kanade.tachiyomi

import eu.kanade.tachiyomi.source.model.SManga

object AppInfo {
    private val SUPPORTED_IMAGE_MIME_TYPES: List<String> =
        listOf(
            "image/avif",
            "image/gif",
            "image/heif",
            "image/jpeg",
            "image/jxl",
            "image/png",
            "image/webp",
            "image/jp2",
        )

    @Volatile
    private var versionCode: Int = 0

    @Volatile
    private var versionName: String = ""

    @Volatile
    private var maxContentRatingProvider: () -> SManga.ContentRating = { SManga.ContentRating.Adults }

    fun configure(
        versionCode: Int,
        versionName: String,
        maxContentRating: () -> SManga.ContentRating,
    ) {
        this.versionCode = versionCode
        this.versionName = versionName
        maxContentRatingProvider = maxContentRating
    }

    fun getVersionCode(): Int = versionCode

    fun getVersionName(): String = versionName

    fun getMaxContentRating(): SManga.ContentRating = maxContentRatingProvider()

    fun getSupportedImageMimeTypes(): List<String> = SUPPORTED_IMAGE_MIME_TYPES
}
