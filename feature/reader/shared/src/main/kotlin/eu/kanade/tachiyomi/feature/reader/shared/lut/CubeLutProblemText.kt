package eu.kanade.tachiyomi.feature.reader.shared.lut

import androidx.annotation.StringRes
import eu.kanade.tachiyomi.feature.reader.shared.R

/** The reason shown in `reader_color_lut_invalid`. */
@StringRes
fun CubeLutProblem.reasonRes(): Int =
    when (this) {
        CubeLutProblem.NOT_3D -> R.string.reader_color_lut_problem_not_3d
        CubeLutProblem.UNSUPPORTED_SIZE -> R.string.reader_color_lut_problem_size
        CubeLutProblem.BAD_HEADER -> R.string.reader_color_lut_problem_header
        CubeLutProblem.BAD_ENTRY -> R.string.reader_color_lut_problem_entry
        CubeLutProblem.WRONG_ENTRY_COUNT -> R.string.reader_color_lut_problem_count
        CubeLutProblem.TOO_LARGE -> R.string.reader_color_lut_problem_too_large
        CubeLutProblem.UNREADABLE -> R.string.reader_color_lut_problem_unreadable
    }
