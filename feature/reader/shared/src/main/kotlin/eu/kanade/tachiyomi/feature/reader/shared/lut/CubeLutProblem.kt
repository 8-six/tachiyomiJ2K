package eu.kanade.tachiyomi.feature.reader.shared.lut

/** Why a chosen file cannot be used as the reader's colour LUT. */
enum class CubeLutProblem {
    /** No `LUT_3D_SIZE`, or a 1D table, which the page shader cannot apply. */
    NOT_3D,

    /** `LUT_3D_SIZE` is not a number between [CubeLut.MIN_SIZE] and [CubeLut.MAX_SIZE]. */
    UNSUPPORTED_SIZE,

    /** A `DOMAIN_MIN`, `DOMAIN_MAX` or `LUT_3D_INPUT_RANGE` line without valid numbers, or an empty range. */
    BAD_HEADER,

    /** A table line that is not three finite numbers. */
    BAD_ENTRY,

    /** More or fewer table lines than `LUT_3D_SIZE`³. */
    WRONG_ENTRY_COUNT,

    /** Larger than any `.cube` file of [CubeLut.MAX_SIZE] could be. */
    TOO_LARGE,

    /** The file could not be opened or read. */
    UNREADABLE,
}
