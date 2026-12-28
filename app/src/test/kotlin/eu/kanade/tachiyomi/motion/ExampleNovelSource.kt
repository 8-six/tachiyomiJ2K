package eu.kanade.tachiyomi.motion

import eu.kanade.tachiyomi.core.domain.MediaKind
import eu.kanade.tachiyomi.extension.novel.NovelPluginSource
import eu.kanade.tachiyomi.extension.novel.NovelTextSource
import eu.kanade.tachiyomi.source.model.SChapter

internal class ExampleNovelSource :
    ExampleSource(id = ID, name = "Novelaria", kind = MediaKind.NOVEL),
    NovelTextSource {
    override suspend fun getChapterText(chapter: SChapter): String =
        List(PARAGRAPHS) { index -> "<p>${TEXT[index % TEXT.size]}</p>" }
            .joinToString(separator = "", prefix = "<h2>${chapter.name}</h2>")

    companion object {
        const val PLUGIN = "novelaria"
        val ID: Long = NovelPluginSource.sourceIdOf(PLUGIN)

        private const val PARAGRAPHS = 40
        private val TEXT =
            listOf(
                "A primeira carta chegou molhada, embora não chovesse havia semanas. O carteiro a deixou sobre o " +
                    "balcão sem dizer nada, e saiu olhando para os próprios sapatos.",
                "— Quem manda carta para um cais fechado? — perguntou Helena.",
                "Ninguém respondeu. Do lado de fora, as cordas batiam nos mastros num ritmo que ela conhecia da " +
                    "infância, três batidas curtas e uma longa, como quem chama alguém pelo nome.",
                "Ela abriu o envelope com a unha. Dentro havia uma folha em branco e um punhado de sal.",
            )
    }
}
