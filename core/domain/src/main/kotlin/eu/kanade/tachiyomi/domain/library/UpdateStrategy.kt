package eu.kanade.tachiyomi.domain.library

enum class UpdateStrategy {
    ALWAYS_UPDATE,
    ONLY_FETCH_ONCE,
    ;

    val isLibraryUpdateAllowed: Boolean get() = this == ALWAYS_UPDATE

    companion object {
        fun fromStored(value: Int): UpdateStrategy =
            entries.firstOrNull { strategy -> strategy.ordinal == value } ?: ALWAYS_UPDATE
    }
}
