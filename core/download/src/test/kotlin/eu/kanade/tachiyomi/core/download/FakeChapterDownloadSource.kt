package eu.kanade.tachiyomi.core.download

class FakeChapterDownloadSource(
    var content: (DownloadTarget) -> ChapterContentSource? = { target ->
        ChapterContentSource.Manga(
            pages =
                listOf(
                    RemoteFile(
                        url = "https://img/${target.chapter.path}",
                        fileName = "001.jpg",
                    ),
                ),
        )
    },
    var loader: (String) -> ByteArray = { byteArrayOf(1) },
) : ChapterDownloadSource {
    override fun resolve(target: DownloadTarget): ChapterContentSource? = content(target)

    override fun load(url: String): ByteArray = loader(url)
}
