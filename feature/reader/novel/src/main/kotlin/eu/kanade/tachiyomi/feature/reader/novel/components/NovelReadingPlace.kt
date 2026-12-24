package eu.kanade.tachiyomi.feature.reader.novel.components

import androidx.compose.runtime.saveable.listSaver
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelChapterText
import eu.kanade.tachiyomi.feature.reader.novel.state.NovelJump

private const val NO_ID = -1L

/** The line on screen and the last jump made, kept across a rotation: the jump must not replay over the line. */
internal class NovelReadingPlace(
    private var jumpId: Long = NO_ID,
    private var chapterPath: String? = null,
    private var offset: Long = 0L,
) {
    fun show(
        chapterPath: String,
        offset: Long,
    ) {
        this.chapterPath = chapterPath
        this.offset = offset
    }

    /** Where to go for [jump]: the line kept, if this jump was already made and its chapter is still loaded. */
    fun resume(
        jump: NovelJump,
        chapters: List<NovelChapterText>,
    ): NovelJump {
        val kept = chapterPath?.takeIf { path -> jumpId == jump.id && chapters.any { it.path == path } }

        jumpId = jump.id

        return kept?.let { path -> jump.copy(chapterPath = path, offset = offset) } ?: jump
    }

    companion object {
        val Saver =
            listSaver<NovelReadingPlace, Any?>(
                save = { place -> listOf(place.jumpId, place.chapterPath, place.offset) },
                restore = { saved ->
                    NovelReadingPlace(
                        jumpId = saved[0] as? Long ?: NO_ID,
                        chapterPath = saved[1] as? String,
                        offset = saved[2] as? Long ?: 0L,
                    )
                },
            )
    }
}
