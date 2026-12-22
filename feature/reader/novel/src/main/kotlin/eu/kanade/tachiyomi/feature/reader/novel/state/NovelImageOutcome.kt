package eu.kanade.tachiyomi.feature.reader.novel.state

/** What came of taking an illustration out, until the viewer has shown it. */
sealed interface NovelImageOutcome {
    data object Saved : NovelImageOutcome

    data object Failed : NovelImageOutcome

    data class ReadyToShare(
        val uri: String,
    ) : NovelImageOutcome
}
