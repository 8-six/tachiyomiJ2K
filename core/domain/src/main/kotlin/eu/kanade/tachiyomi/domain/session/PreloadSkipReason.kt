package eu.kanade.tachiyomi.domain.session

enum class PreloadSkipReason {
    NO_NEXT_CHAPTER,
    ALREADY_LOADED,
    IS_LOADING,
    NOT_NEAR_END,
    NO_AVAILABLE_SOURCE,
}
