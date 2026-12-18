package eu.kanade.tachiyomi.feature.reader.shared.lut

sealed interface ReaderLutImport {
    /** The file replaced the saved LUT; [name] is its display name, for `pref_reader_lut_name`. */
    data class Imported(
        val name: String,
        val lut: ReaderLut,
    ) : ReaderLutImport

    /** The file was not used and the saved LUT is unchanged. */
    data class Invalid(
        val problem: CubeLutProblem,
    ) : ReaderLutImport
}
