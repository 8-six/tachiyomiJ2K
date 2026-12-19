package eu.kanade.tachiyomi.feature.reader.manga.state

import eu.kanade.tachiyomi.feature.reader.shared.lut.CubeLutProblem
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLut
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutFiles
import eu.kanade.tachiyomi.feature.reader.shared.lut.ReaderLutImport

/** A saved LUT in memory: [import] answers with [importResult] and, when it imports, makes that LUT the saved one. */
internal class FakeReaderLutFiles(
    var saved: ReaderLut? = null,
    var importResult: ReaderLutImport = ReaderLutImport.Invalid(CubeLutProblem.UNREADABLE),
) : ReaderLutFiles {
    var loads = 0
        private set
    val imports = mutableListOf<String>()

    override fun load(): ReaderLut? {
        loads++

        return saved
    }

    override fun import(uri: String): ReaderLutImport {
        imports += uri
        (importResult as? ReaderLutImport.Imported)?.let { imported -> saved = imported.lut }

        return importResult
    }
}
