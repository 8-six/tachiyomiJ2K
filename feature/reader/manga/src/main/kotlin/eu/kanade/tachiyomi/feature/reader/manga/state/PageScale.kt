package eu.kanade.tachiyomi.feature.reader.manga.state

/** `pref_image_scale_type_key` for paged modes; smart fit has no page analysis here and fits the screen. */
enum class PageScale(
    val prefValue: Int,
) {
    FIT_SCREEN(prefValue = 1),
    STRETCH(prefValue = 2),
    FIT_WIDTH(prefValue = 3),
    FIT_HEIGHT(prefValue = 4),
    ORIGINAL(prefValue = 5),
    SMART_FIT(prefValue = 6),
    ;

    companion object {
        fun fromPreference(value: Int): PageScale =
            entries.firstOrNull { scale -> scale.prefValue == value } ?: FIT_SCREEN
    }
}
