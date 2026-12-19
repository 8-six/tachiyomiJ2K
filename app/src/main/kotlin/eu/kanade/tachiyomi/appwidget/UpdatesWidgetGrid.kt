package eu.kanade.tachiyomi.appwidget

/** The rows and columns of covers that fit a widget, as J2K counts them. */
data class UpdatesWidgetGrid(
    val rows: Int,
    val columns: Int,
) {
    val cellCount: Int get() = rows * columns

    companion object {
        // A cover is 58 x 87 dp with 3 dp on each side and 4 dp above and below, as in J2K.
        private const val CELL_WIDTH_DP = 64f
        private const val CELL_HEIGHT_DP = 95f

        // Glance draws at most 10 children in a row or column.
        private const val MAX_PER_AXIS = 10

        // The launcher refuses a widget whose bitmaps pass its memory ceiling, so J2K never draws more covers.
        const val MAX_CELLS = 24

        /** At least one cell, since the size launchers report is not reliable. */
        fun fitting(
            widthDp: Float,
            heightDp: Float,
        ): UpdatesWidgetGrid {
            var rows = (heightDp / CELL_HEIGHT_DP).toInt().coerceIn(minimumValue = 1, maximumValue = MAX_PER_AXIS)
            var columns = (widthDp / CELL_WIDTH_DP).toInt().coerceIn(minimumValue = 1, maximumValue = MAX_PER_AXIS)

            while (rows * columns > MAX_CELLS) {
                if (rows >= columns) rows-- else columns--
            }

            return UpdatesWidgetGrid(rows = rows, columns = columns)
        }
    }
}
