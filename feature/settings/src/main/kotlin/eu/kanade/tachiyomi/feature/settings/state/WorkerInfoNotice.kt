package eu.kanade.tachiyomi.feature.settings.state

/** A one-shot result of a confirmed action, shown as a snackbar. */
enum class WorkerInfoNotice {
    STARTED,
    NOT_STARTED,
    CANCELLED,
}
