package eu.kanade.tachiyomi.feature.reader.manga.state

/** Whether the reader consumes a key event, and the action it starts, if any; held keys repeat only some actions. */
data class ReaderKeyResult(
    val isHandled: Boolean,
    val action: ReaderAction? = null,
)
