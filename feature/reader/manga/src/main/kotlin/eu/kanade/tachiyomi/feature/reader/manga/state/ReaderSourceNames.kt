package eu.kanade.tachiyomi.feature.reader.manga.state

/** The name of an installed source, which J2K reads to guess how its series are read. */
fun interface ReaderSourceNames {
    fun sourceName(sourceId: Long): String?
}
