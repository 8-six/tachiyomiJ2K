package eu.kanade.tachiyomi.domain.library

enum class SmartMergeMode {
    FOLLOW_GLOBAL,
    ENABLED,
    DISABLED,
    ;

    companion object {
        fun fromStored(value: Int): SmartMergeMode =
            when (value) {
                1 -> ENABLED
                2 -> DISABLED
                else -> FOLLOW_GLOBAL
            }
    }
}
