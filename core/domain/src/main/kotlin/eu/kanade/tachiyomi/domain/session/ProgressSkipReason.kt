package eu.kanade.tachiyomi.domain.session

enum class ProgressSkipReason {
    UNCHANGED,
    REGRESSED,
    ALREADY_READ,
    BELOW_THRESHOLD,
}
