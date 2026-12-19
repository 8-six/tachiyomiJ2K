package eu.kanade.tachiyomi.feature.reader.shared.lut

sealed interface CubeLutResult {
    data class Parsed(
        val lut: CubeLut,
    ) : CubeLutResult

    data class Invalid(
        val problem: CubeLutProblem,
    ) : CubeLutResult
}
